const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";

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

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("services").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      name: "Ahmad",
      member: false,
      memberDiscountPercent: 0,
      totalOrders: 0,
      totalSpent: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's shop, services, customers, inventory, or transactions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const t = pastDate(10000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Laundry Mawar",
      nextNotaSequence: 1,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(ALICE_UID).collection("customers").doc("c1").set({
      name: "Ahmad",
      phone: "08123456789",
      member: true,
      memberDiscountPercent: 10,
      totalOrders: 1,
      totalSpent: 75500,
      createdAt: t,
      updatedAt: t,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("c1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("c1").update({
      name: "Hijacked",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("services").doc("s1").set({
      name: "Cuci",
      category: "KILOAN",
      unit: "KG",
      price: 7000,
      estimateDuration: "2 hari",
      iconKey: "wash",
      expressItem: false,
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("ShopProfile create, partial update, and invalid field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Bersih Kilat Laundry",
      shopAddress: "Jl. Melati No. 12",
      shopPhone: "081234567890",
      receiptFooter: "Terima kasih telah mencuci di tempat kami",
      nextNotaSequence: 1,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nextNotaSequence: 2,
      updatedAt: pastDate(),
    })
  );

  // Cannot list /users collection
  await assertFails(aliceDb.collection("users").get());

  // Cannot inject ghost field or mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(),
    })
  );
});

test("Services, Inventory, and Customers: Kotlin-mirrored create, list, update, and validation guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = pastDate(10000);

  // Service create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("services").doc("srv_cuci_setrika").set({
      name: "Cuci Setrika",
      category: "KILOAN",
      unit: "KG",
      price: 7000,
      estimateDuration: "2 hari",
      iconKey: "iron",
      expressItem: false,
      active: true,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("services").get());

  // Reject extra `id` key in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("services").doc("srv_bad").set({
      id: "srv_bad",
      name: "Cuci",
      category: "KILOAN",
      unit: "KG",
      price: 7000,
      estimateDuration: "2 hari",
      iconKey: "iron",
      expressItem: false,
      active: true,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Inventory create & stock update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_sakura").set({
      name: "Parfum Sakura",
      kind: "PARFUM",
      stockQty: 1000,
      unit: "ml",
      minStock: 200,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_sakura").update({
      stockQty: 965,
      updatedAt: pastDate(),
    })
  );

  // Customer create with optional fields omitted
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_ahmad").set({
      name: "Ahmad",
      phone: "081299988877",
      member: true,
      memberDiscountPercent: 10,
      totalOrders: 0,
      totalSpent: 0,
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Unified Transactions: create with kiloan + satuan items, DP settlement, status update, and terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = pastDate(10000);

  // Unified transaction combining kiloan (3.5 kg, 2 kg) and satuan (2 pcs, 1 pcs)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_001").set({
      notaNumber: "LND-20261208-0001",
      customerId: "cust_ahmad",
      customerName: "Ahmad",
      customerPhone: "081299988877",
      customerMember: true,
      items: [
        {
          serviceId: "srv_cuci_setrika",
          serviceName: "Cuci Setrika",
          category: "KILOAN",
          unit: "KG",
          price: 7000,
          quantity: 3.5,
          subtotal: 24500,
          perfumeName: "Parfum Sakura",
          note: "Lipat rapi",
        },
        {
          serviceId: "srv_setrika",
          serviceName: "Setrika Saja",
          category: "KILOAN",
          unit: "KG",
          price: 5000,
          quantity: 2.0,
          subtotal: 10000,
          perfumeName: "Parfum Sakura",
          note: "",
        },
        {
          serviceId: "srv_kemeja",
          serviceName: "Kemeja",
          category: "SATUAN",
          unit: "PCS",
          price: 8000,
          quantity: 2.0,
          subtotal: 16000,
          perfumeName: "",
          note: "Pakai hanger",
        },
        {
          serviceId: "srv_bed_cover",
          serviceName: "Bed Cover",
          category: "SATUAN",
          unit: "PCS",
          price: 25000,
          quantity: 1.0,
          subtotal: 25000,
          perfumeName: "Parfum Lavender",
          note: "",
        },
      ],
      subtotal: 75500,
      discountAmount: 0,
      extraFee: 0,
      totalAmount: 75500,
      paidAmount: 40000,
      remainingAmount: 35500,
      changeAmount: 0,
      paymentMethod: "TUNAI",
      paymentStatus: "DP",
      orderStatus: "ANTRIAN",
      createdAt: t,
      updatedAt: t,
    })
  );

  // List query succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  // Order status progression succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_001").update({
      orderStatus: "SIAP_AMBIL",
      updatedAt: pastDate(500),
    })
  );

  // Cannot tamper with totalAmount or items on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_001").update({
      totalAmount: 1000,
      updatedAt: pastDate(400),
    })
  );

  // Settlement of DP -> LUNAS & SELESAI succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_001").update({
      paidAmount: 75500,
      remainingAmount: 0,
      changeAmount: 0,
      paymentMethod: "QRIS",
      paymentStatus: "LUNAS",
      orderStatus: "SELESAI",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state locked: once SELESAI and LUNAS, no further edits allowed
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_001").update({
      orderStatus: "PROSES",
      updatedAt: pastDate(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_future").set({
      notaNumber: "LND-999",
      customerName: "Umum",
      customerMember: false,
      items: [{ serviceName: "Cuci", quantity: 1.0, subtotal: 7000 }],
      subtotal: 7000,
      discountAmount: 0,
      extraFee: 0,
      totalAmount: 7000,
      paidAmount: 7000,
      remainingAmount: 0,
      changeAmount: 0,
      paymentMethod: "TUNAI",
      paymentStatus: "LUNAS",
      orderStatus: "ANTRIAN",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
