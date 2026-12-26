const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_merchant_123";
const BOB_UID = "bob_merchant_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 2000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any store collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("sales").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("stock_movements").get());

  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      userId: ALICE_UID,
      name: "Ceramic Mug",
      category: "Home",
      quantity: 12,
      lowStockThreshold: 4,
      unitPrice: 18.0,
      costPrice: 8.5,
      unitLabel: "pcs",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Store profile: owner create, partial update, immutable guards, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      storeName: "Corner Goods",
      ownerName: "Alice",
      currencySymbol: "$",
      lowStockDefault: 5,
      taxRatePercent: 7.5,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      storeName: "Corner Goods & Co.",
      updatedAt: pastDate(1000),
    })
  );

  // Reject listing root /users collection
  await assertFails(alice.collection("users").get());

  // Reject cross-user read and write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      storeName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Products: owner CRUD, atomic quantity update, rejects ghost fields, id field, negative stock, and future timestamps", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const productsRef = alice.collection("users").doc(ALICE_UID).collection("products");

  // Exact Kotlin create payload (no @DocumentId `id` key)
  await assertSucceeds(
    productsRef.doc("prod_1").set({
      userId: ALICE_UID,
      name: "House Blend Coffee 250g",
      sku: "COF-250",
      category: "Beverages",
      quantity: 20,
      lowStockThreshold: 5,
      unitPrice: 14.5,
      costPrice: 7.0,
      supplier: "Roast Co",
      unitLabel: "bag",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query on own subcollection succeeds (even when empty for bob)
  await assertSucceeds(productsRef.get());
  await assertSucceeds(bob.collection("users").doc(BOB_UID).collection("products").get());

  // Quantity-only update (used during Sale / Restock batch)
  await assertSucceeds(
    productsRef.doc("prod_1").update({
      quantity: 17,
      updatedAt: pastDate(1000),
    })
  );

  // Full product edit preserving createdAt and userId
  await assertSucceeds(
    productsRef.doc("prod_1").update({
      name: "House Blend Coffee 300g",
      sku: "COF-300",
      category: "Beverages",
      quantity: 25,
      lowStockThreshold: 6,
      unitPrice: 16.0,
      costPrice: 7.5,
      supplier: "Roast Co",
      unitLabel: "bag",
      updatedAt: pastDate(500),
    })
  );

  // Reject negative stock
  await assertFails(
    productsRef.doc("prod_1").update({
      quantity: -1,
      updatedAt: pastDate(200),
    })
  );

  // Reject @DocumentId `id` in payload
  await assertFails(
    productsRef.doc("prod_2").set({
      id: "prod_2",
      userId: ALICE_UID,
      name: "Bad ID Field",
      category: "General",
      quantity: 5,
      lowStockThreshold: 2,
      unitPrice: 10.0,
      costPrice: 4.0,
      unitLabel: "pcs",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field
  await assertFails(
    productsRef.doc("prod_3").set({
      userId: ALICE_UID,
      name: "Ghost Product",
      category: "General",
      quantity: 5,
      lowStockThreshold: 2,
      unitPrice: 10.0,
      costPrice: 4.0,
      unitLabel: "pcs",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    productsRef.doc("prod_4").set({
      userId: ALICE_UID,
      name: "Future Product",
      category: "General",
      quantity: 5,
      lowStockThreshold: 2,
      unitPrice: 10.0,
      costPrice: 4.0,
      unitLabel: "pcs",
      createdAt: futureDate(),
      updatedAt: created,
    })
  );

  // Reject cross-user read, list, update, delete
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(productsRef.doc("prod_1").delete());
});

test("Sales, expenses, and immutable stock movements enforce schema & ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const aliceDoc = alice.collection("users").doc(ALICE_UID);

  // Valid sale
  await assertSucceeds(
    aliceDoc.collection("sales").doc("sale_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "House Blend Coffee",
      quantitySold: 2,
      unitPrice: 14.5,
      unitCost: 7.0,
      totalAmount: 29.0,
      totalProfit: 15.0,
      paymentMethod: "CARD",
      note: "Morning customer",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid sale note/payment update
  await assertSucceeds(
    aliceDoc.collection("sales").doc("sale_1").update({
      paymentMethod: "CASH",
      note: "Updated to cash",
      updatedAt: pastDate(500),
    })
  );

  // Reject tampering with sale totalAmount
  await assertFails(
    aliceDoc.collection("sales").doc("sale_1").update({
      totalAmount: 0.0,
      updatedAt: pastDate(200),
    })
  );

  // Reject invalid payment method
  await assertFails(
    aliceDoc.collection("sales").doc("sale_bad").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Tea",
      quantitySold: 1,
      unitPrice: 5.0,
      unitCost: 2.0,
      totalAmount: 5.0,
      totalProfit: 3.0,
      paymentMethod: "CRYPTO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid expense
  await assertSucceeds(
    aliceDoc.collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      title: "Paper Bags Bundle",
      category: "RESTOCK",
      amount: 42.5,
      note: "500 count",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject zero or negative expense
  await assertFails(
    aliceDoc.collection("expenses").doc("exp_bad").set({
      userId: ALICE_UID,
      title: "Free Item",
      category: "OTHER",
      amount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid stock movement
  await assertSucceeds(
    aliceDoc.collection("stock_movements").doc("mov_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "House Blend Coffee",
      delta: -2,
      newQuantity: 18,
      reason: "SALE",
      note: "Sale #sale_1",
      createdAt: ts,
    })
  );

  // Stock movements are immutable (updates strictly denied)
  await assertFails(
    aliceDoc.collection("stock_movements").doc("mov_1").update({
      delta: 10,
    })
  );

  // Cross-user access strictly denied
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("sales").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("stock_movements").get());
});
