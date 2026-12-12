const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write workbooks or sheets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/workbooks`).get()
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/workbooks/wb_1`).set({
      userId: ALICE_UID,
      title: "Unauthorized",
      activeSheetId: "sheet_1",
      sheetOrder: ["sheet_1"],
      starred: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/workbooks/wb_1/sheets/sheet_1`).get()
  );
});

test("Authenticated owner: valid batch create, partial update, and queries succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const wbRef = aliceDb.doc(`users/${ALICE_UID}/workbooks/wb_q4_rev`);
  const sheetRef = aliceDb.doc(
    `users/${ALICE_UID}/workbooks/wb_q4_rev/sheets/sheet_1`
  );

  // Atomic batch creation mirroring WorkbookRepository.createWorkbook()
  const batch = aliceDb.batch();
  batch.set(wbRef, {
    userId: ALICE_UID,
    title: "Q4 Financial Model",
    activeSheetId: "sheet_1",
    sheetOrder: ["sheet_1"],
    description: "Quarterly revenue & margin model",
    starred: true,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(sheetRef, {
    userId: ALICE_UID,
    name: "Revenue",
    rowCount: 50,
    colCount: 26,
    frozenRows: 1,
    frozenCols: 1,
    cells: {
      A1: { raw: "Region", bold: true },
      B1: { raw: "Q4 Sales", bold: true },
      B2: { raw: "145000", format: "CURRENCY" },
    },
    charts: [
      {
        id: "chart_1",
        title: "Regional Revenue",
        type: "BAR",
        labelRange: "A2:A5",
        valueRange: "B2:B5",
      },
    ],
    columnWidths: { A: 140, B: 120 },
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // List workbooks and sheets matching repository queries
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/workbooks`).get()
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/workbooks/wb_q4_rev/sheets`).get()
  );

  // Partial update on workbook & sheet
  await assertSucceeds(
    wbRef.update({
      title: "Q4 Revised Model",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    sheetRef.update({
      cells: {
        A1: { raw: "Region", bold: true },
        B1: { raw: "Q4 Sales", bold: true },
        B2: { raw: "162000", format: "CURRENCY" },
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field ("Shadow Update") and immutable createdAt overwrite
  await assertFails(
    wbRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    wbRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    sheetRef.update({
      name: "Tampered",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Reject @DocumentId 'id' leakage
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/workbooks/wb_bad`).set({
      id: "wb_bad",
      userId: ALICE_UID,
      title: "Bad ID Field",
      activeSheetId: "sheet_1",
      sheetOrder: ["sheet_1"],
      starred: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's workbooks or sheets", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`users/${ALICE_UID}/workbooks/wb_private`).set({
      userId: ALICE_UID,
      title: "Private Budget",
      activeSheetId: "sheet_1",
      sheetOrder: ["sheet_1"],
      starred: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.doc(`users/${ALICE_UID}/workbooks/wb_private/sheets/sheet_1`).set({
      userId: ALICE_UID,
      name: "Sheet1",
      rowCount: 50,
      colCount: 26,
      frozenRows: 1,
      frozenCols: 0,
      cells: {},
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/workbooks`).get()
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/workbooks/wb_private`).get()
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/workbooks/wb_private`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/workbooks/wb_private/sheets/sheet_1`).get()
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/workbooks/wb_private/sheets/sheet_1`).delete()
  );
});

test("Orphaned sheet write without parent workbook fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/workbooks/nonexistent_wb/sheets/sheet_1`).set({
      userId: ALICE_UID,
      name: "Orphan",
      rowCount: 50,
      colCount: 26,
      frozenRows: 1,
      frozenCols: 0,
      cells: {},
      createdAt: created,
      updatedAt: created,
    })
  );
});
