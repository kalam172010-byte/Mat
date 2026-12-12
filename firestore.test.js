const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("materials").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bills").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("shop").doc("profile").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      expenseDate: "2026-12-11",
      category: "Diesel",
      amount: 500,
      note: "Fuel",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Shop profile: create, edit, bill counter increment, reject cross-user and extra keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("shop").doc("profile");
  await assertSucceeds(
    profileRef.set({
      shopName: "காமராஜ் பில்டிங் மெட்டீரியல் & சப்ளையர்ஸ்",
      address: "Near Udayar Theru Arch, Koovathur",
      phone: "8012637218",
      ownerName: "Thambi Ira. Govindarajan",
      nextBillNumber: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial edit
  await assertSucceeds(
    profileRef.update({
      phone: "8012637219",
      updatedAt: pastDate(1000),
    })
  );

  // Valid bill number increment
  await assertSucceeds(
    profileRef.update({
      nextBillNumber: 2,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read & write
  const bobRef = bobDb.collection("users").doc(ALICE_UID).collection("shop").doc("profile");
  await assertFails(bobRef.get());
  await assertFails(bobRef.update({ phone: "9999999999", updatedAt: pastDate(200) }));

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );
});

test("Materials: create, stock update, full edit, delete, reject @DocumentId id key & future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const matRef = aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_sengal");

  await assertSucceeds(
    matRef.set({
      name: "Sengal (Bricks)",
      category: "sengal",
      unit: "pieces",
      buyPrice: 8.5,
      sellPrice: 10.0,
      stockQuantity: 5000,
      lowStockAlertLevel: 500,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Stock-only update (billing deduction / purchase addition)
  await assertSucceeds(
    matRef.update({
      stockQuantity: 4500,
      updatedAt: pastDate(1000),
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_bad").set({
      id: "mat_bad",
      name: "Bad",
      category: "cement",
      unit: "bags",
      buyPrice: 350,
      sellPrice: 400,
      stockQuantity: 10,
      lowStockAlertLevel: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_future").set({
      name: "Future",
      category: "steel",
      unit: "kg",
      buyPrice: 60,
      sellPrice: 68,
      stockQuantity: 100,
      lowStockAlertLevel: 20,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    matRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // List query succeeds for owner, fails for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("materials").get());
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("materials").get());
});

test("Bills & Collections: 10-digit mobile enforcement, delivery terminal lock, payment updates, relational check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const billRef = aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_001");

  // Reject invalid 9-digit mobile
  await assertFails(
    billRef.set({
      billNumber: 1,
      billDate: "2026-12-11",
      customerMobile: "801263721",
      items: [{ materialId: "m1", materialName: "Sengal", unit: "pieces", quantity: 100, unitPrice: 10, buyPrice: 8, lineTotal: 1000 }],
      subtotal: 1000,
      discount: 0,
      transportCharge: 200,
      grandTotal: 1200,
      paidAmount: 500,
      creditBalance: 700,
      deliveryStatus: "WAITING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid bill creation (no customerName, no vehicleNumber, no driverName, no deliveryPlace)
  await assertSucceeds(
    billRef.set({
      billNumber: 1,
      billDate: "2026-12-11",
      customerMobile: "9876543210",
      items: [{ materialId: "m1", materialName: "Sengal", unit: "pieces", quantity: 100, unitPrice: 10, buyPrice: 8, lineTotal: 1000 }],
      subtotal: 1000,
      discount: 0,
      transportCharge: 200,
      grandTotal: 1200,
      paidAmount: 500,
      creditBalance: 700,
      deliveryStatus: "WAITING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Action 2: Complete delivery WAITING -> COMPLETED
  await assertSucceeds(
    billRef.update({
      deliveryStatus: "COMPLETED",
      updatedAt: pastDate(3000),
    })
  );

  // Terminal lock: cannot revert COMPLETED -> WAITING
  await assertFails(
    billRef.update({
      deliveryStatus: "WAITING",
      updatedAt: pastDate(2000),
    })
  );

  // Action 1: Record customer credit payment even after delivery COMPLETED
  await assertSucceeds(
    billRef.update({
      paidAmount: 1200,
      creditBalance: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Valid collection record referencing existing bill
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_001").set({
      billId: "bill_001",
      billNumber: 1,
      customerMobile: "9876543210",
      collectionDate: "2026-12-11",
      amount: 700,
      note: "Paid in cash",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Reject orphaned collection referencing non-existent bill
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_orphan").set({
      billId: "does_not_exist",
      billNumber: 99,
      customerMobile: "9876543210",
      collectionDate: "2026-12-11",
      amount: 500,
      note: "",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Purchases & Expenses: valid create/update and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  const purRef = aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("pur_001");
  await assertSucceeds(
    purRef.set({
      purchaseDate: "2026-12-11",
      supplierName: "Sri Murugan Agencies",
      supplierPhone: "9840012345",
      materialId: "mat_cement",
      materialName: "Cement ACC",
      quantity: 100,
      unit: "bags",
      unitBuyPrice: 360,
      totalAmount: 36000,
      paidAmount: 20000,
      dueAmount: 16000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Supplier payment update
  await assertSucceeds(
    purRef.update({
      paidAmount: 36000,
      dueAmount: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Expense create & update
  const expRef = aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_001");
  await assertSucceeds(
    expRef.set({
      expenseDate: "2026-12-11",
      category: "Labour",
      amount: 1200,
      note: "Unloading bricks",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    expRef.update({
      amount: 1500,
      note: "Unloading bricks & sand",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("purchases").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expenses").get());
});
