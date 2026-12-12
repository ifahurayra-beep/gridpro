package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

enum class WorkbookTemplate(val label: String, val subtitle: String) {
    BLANK("Blank Workbook", "Clean 50x26 grid ready for formulas & charts"),
    FINANCIAL_MODEL("Q4 Financial Model", "Multi-sheet P&L, regional breakdown & KPI forecast"),
    SAAS_METRICS("SaaS Unit Economics", "MRR cohorts, churn, CAC payback & LTV charts"),
    INVENTORY_LEDGER("Inventory & Supply", "SKU stock, reorder thresholds & supplier value")
}

class WorkbookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : WorkbookStorage {
    override val isCloudSynced: Boolean = true

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        FirebaseAuth.getInstance()
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeWorkbooks(userId: String): Flow<List<WorkbookRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/workbooks"
        emitAll(
            db.collection("users").document(userId).collection("workbooks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkbookRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<WorkbookRecord> { it.starred }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSheets(userId: String, workbookId: String): Flow<List<SheetRecord>> = flow {
        require(userId.isNotBlank() && workbookId.isNotBlank()) { "User ID and Workbook ID must not be blank" }
        val path = "users/$userId/workbooks/$workbookId/sheets"
        emitAll(
            db.collection("users").document(userId)
                .collection("workbooks").document(workbookId)
                .collection("sheets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SheetRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createWorkbook(
        title: String,
        template: WorkbookTemplate,
        customCells: Map<String, CellData>?
    ): Result<String> {
        val cleanTitle = title.trim().ifBlank { "Untitled Workbook" }.take(120)
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val wbId = "wb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$uidPreview/workbooks/$wbId"
        return try {
            val uid = requireUserId()
            val wbRef = db.collection("users").document(uid).collection("workbooks").document(wbId)
            docPath = wbRef.path

            val seedSheets = if (customCells != null) {
                listOf(
                    Triple(
                        "sheet_1",
                        "Imported",
                        Triple(
                            maxOf(50L, (customCells.keys.mapNotNull { CellCoord.parseA1(it)?.row }.maxOrNull() ?: 0) + 20L),
                            maxOf(26L, (customCells.keys.mapNotNull { CellCoord.parseA1(it)?.col }.maxOrNull() ?: 0) + 6L),
                            customCells to emptyList<ChartConfig>()
                        )
                    )
                )
            } else {
                WorkbookTemplates.buildTemplateSheets(template)
            }

            val sheetOrder = seedSheets.map { it.first }
            val batch = db.batch()

            batch.set(
                wbRef,
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "activeSheetId" to sheetOrder.first(),
                    "sheetOrder" to sheetOrder,
                    "description" to template.subtitle.take(300),
                    "starred" to (template == WorkbookTemplate.FINANCIAL_MODEL),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            for ((sheetId, sheetName, payload) in seedSheets) {
                val (rows, cols, dataPair) = payload
                val (cellMap, chartList) = dataPair
                val freezeRows = if (template == WorkbookTemplate.BLANK) 0L else 1L
                val freezeCols = if (template == WorkbookTemplate.FINANCIAL_MODEL) 1L else 0L
                val sheetRef = wbRef.collection("sheets").document(sheetId)
                val sheetPayload = mapOf(
                    "userId" to uid,
                    "name" to sheetName.take(60),
                    "rowCount" to rows.coerceIn(10L, 500L),
                    "colCount" to cols.coerceIn(5L, 52L),
                    "frozenRows" to freezeRows,
                    "frozenCols" to freezeCols,
                    "cells" to cellMap.mapValues { (_, c) -> c.toFirestoreMap() },
                    "charts" to chartList.map { it.toFirestoreMap() },
                    "columnWidths" to mapOf("A" to 140L, "B" to 116L, "C" to 116L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(sheetRef, sheetPayload)
            }

            batch.commit().await()
            Result.success(wbId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateWorkbookMetadata(
        workbookId: String,
        title: String?,
        activeSheetId: String?,
        starred: Boolean?
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/workbooks/$workbookId"
        return try {
            val uid = requireUserId()
            require(workbookId.isNotBlank()) { "Workbook ID required" }
            val ref = db.collection("users").document(uid).collection("workbooks").document(workbookId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            title?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["title"] = it.take(120) }
            activeSheetId?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["activeSheetId"] = it.take(64) }
            starred?.let { updates["starred"] = it }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveSheet(
        workbookId: String,
        sheetId: String,
        name: String,
        rowCount: Long,
        colCount: Long,
        frozenRows: Long,
        frozenCols: Long,
        cells: Map<String, CellData>,
        charts: List<ChartConfig>,
        columnWidths: Map<String, Int>
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/workbooks/$workbookId/sheets/$sheetId"
        return try {
            val uid = requireUserId()
            require(workbookId.isNotBlank() && sheetId.isNotBlank()) { "IDs required" }
            val ref = db.collection("users").document(uid)
                .collection("workbooks").document(workbookId)
                .collection("sheets").document(sheetId)
            docPath = ref.path

            val nonEmptyCells = cells.filterValues { it.raw.isNotEmpty() || !it.style.isDefault() }
                .entries.take(5000)
                .associate { (k, v) -> k to v.toFirestoreMap() }

            val updates = mapOf(
                "name" to name.trim().ifBlank { "Sheet" }.take(60),
                "rowCount" to rowCount.coerceIn(10L, 500L),
                "colCount" to colCount.coerceIn(5L, 52L),
                "frozenRows" to frozenRows.coerceIn(0L, 10L),
                "frozenCols" to frozenCols.coerceIn(0L, 5L),
                "cells" to nonEmptyCells,
                "charts" to charts.take(12).map { it.toFirestoreMap() },
                "columnWidths" to columnWidths.entries.take(52).associate { (k, v) -> k to v.toLong() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addSheet(
        workbook: WorkbookRecord,
        sheetName: String,
        initialCells: Map<String, CellData>,
        initialCharts: List<ChartConfig>
    ): Result<String> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val sheetId = "sheet_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        var docPath = "users/$uidPreview/workbooks/${workbook.id}/sheets/$sheetId"
        return try {
            val uid = requireUserId()
            if (workbook.sheetOrder.size >= 20) {
                return Result.failure(IllegalStateException("Maximum 20 sheets per workbook reached"))
            }
            val wbRef = db.collection("users").document(uid).collection("workbooks").document(workbook.id)
            val sheetRef = wbRef.collection("sheets").document(sheetId)
            docPath = sheetRef.path

            val batch = db.batch()
            batch.update(
                wbRef,
                mapOf(
                    "sheetOrder" to (workbook.sheetOrder + sheetId),
                    "activeSheetId" to sheetId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sheetRef,
                mapOf(
                    "userId" to uid,
                    "name" to sheetName.trim().ifBlank { "Sheet${workbook.sheetOrder.size + 1}" }.take(60),
                    "rowCount" to 50L,
                    "colCount" to 26L,
                    "frozenRows" to if (initialCells.isEmpty()) 0L else 1L,
                    "frozenCols" to 0L,
                    "cells" to initialCells.mapValues { (_, c) -> c.toFirestoreMap() },
                    "charts" to initialCharts.take(12).map { it.toFirestoreMap() },
                    "columnWidths" to mapOf("A" to 148L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(sheetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSheet(workbook: WorkbookRecord, sheetId: String): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/workbooks/${workbook.id}/sheets/$sheetId"
        return try {
            val uid = requireUserId()
            if (workbook.sheetOrder.size <= 1) {
                return Result.failure(IllegalStateException("Workbook must keep at least one sheet"))
            }
            val newOrder = workbook.sheetOrder.filterNot { it == sheetId }
            val nextActive = if (workbook.activeSheetId == sheetId) newOrder.first() else workbook.activeSheetId
            val wbRef = db.collection("users").document(uid).collection("workbooks").document(workbook.id)
            val sheetRef = wbRef.collection("sheets").document(sheetId)
            docPath = sheetRef.path

            val batch = db.batch()
            batch.delete(sheetRef)
            batch.update(
                wbRef,
                mapOf(
                    "sheetOrder" to newOrder,
                    "activeSheetId" to nextActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkbook(workbookId: String): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/workbooks/$workbookId"
        return try {
            val uid = requireUserId()
            val wbRef = db.collection("users").document(uid).collection("workbooks").document(workbookId)
            docPath = wbRef.path
            val sheetsSnap = wbRef.collection("sheets").get().await()
            val batch = db.batch()
            for (doc in sheetsSnap.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(wbRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

}
