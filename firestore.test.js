const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-shalimar-1715cc37-acfc-4725-8267-98b2086044a3";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";
const ADMIN_UID = "admin_saad_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("menu_items").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("waiters").get());

  const now = pastDate();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("menu_items").doc("item_1").set({
      userId: ALICE_UID,
      nameEn: "Chicken Karahi",
      nameUr: "چکن کڑاہی",
      category: "CHICKEN_KARAHI",
      fullPrice: 1400,
      halfPrice: 800,
      priceConfirmed: true,
      featuredSpecial: true,
      available: true,
      imageKey: "chicken_karahi",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's restaurant", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      restaurantName: "Shalimar Hotel & Family Restaurant",
      location: "Chakwal, Pakistan",
      ownerName: "Malik Nazir",
      phone: "+92 333 1234567",
      language: "en",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("menu_items").doc("karahi").set({
      userId: ALICE_UID,
      nameEn: "Chicken Karahi",
      nameUr: "چکن کڑاہی",
      category: "CHICKEN_KARAHI",
      fullPrice: 1400,
      halfPrice: 800,
      priceConfirmed: true,
      featuredSpecial: true,
      available: true,
      imageKey: "chicken_karahi",
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("waiters").doc("w1").set({
      userId: ALICE_UID,
      name: "Bilal Ahmed",
      staffCode: "W-01",
      phone: "+92 300 1112222",
      shift: "EVENING",
      active: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("menu_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("menu_items").doc("karahi").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("menu_items").doc("karahi").update({
      fullPrice: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("waiters").doc("w1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Owner profile create, language update, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      restaurantName: "Shalimar Hotel & Family Restaurant",
      location: "Chakwal, Pakistan",
      ownerName: "Malik Nazir",
      phone: "+92 333 1234567",
      language: "en",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "ur",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
});

test("MenuItem create, partial updates, list query, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const menuRef = aliceDb.collection("users").doc(ALICE_UID).collection("menu_items");

  // Empty subcollection list succeeds
  await assertSucceeds(menuRef.orderBy("sortOrder").get());

  // Create without @DocumentId `id` field
  await assertSucceeds(
    menuRef.doc("chicken_karahi").set({
      userId: ALICE_UID,
      nameEn: "Chicken Karahi",
      nameUr: "چکن کڑاہی",
      category: "CHICKEN_KARAHI",
      descriptionEn: "Traditional sizzling wok karahi with fresh ginger.",
      descriptionUr: "تازہ ادرک اور ٹماٹر کے ساتھ روایتی چکن کڑاہی",
      fullPrice: 1400,
      halfPrice: 800,
      priceConfirmed: true,
      featuredSpecial: true,
      available: true,
      imageKey: "chicken_karahi",
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update: toggle Today's Special
  await assertSucceeds(
    menuRef.doc("chicken_karahi").update({
      featuredSpecial: false,
      updatedAt: pastDate(2000),
    })
  );

  // Partial update: edit price
  await assertSucceeds(
    menuRef.doc("chicken_karahi").update({
      fullPrice: 1500,
      halfPrice: 850,
      priceConfirmed: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject unexpected @DocumentId `id` key on create
  await assertFails(
    menuRef.doc("bad_item").set({
      id: "bad_item",
      userId: ALICE_UID,
      nameEn: "Bad Dish",
      nameUr: "غلط ڈش",
      category: "BBQ",
      fullPrice: 500,
      priceConfirmed: true,
      featuredSpecial: false,
      available: true,
      imageKey: "chicken_tikka",
      sortOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    menuRef.doc("future_item").set({
      userId: ALICE_UID,
      nameEn: "Future Dish",
      nameUr: "ڈش",
      category: "BBQ",
      fullPrice: 500,
      priceConfirmed: true,
      featuredSpecial: false,
      available: true,
      imageKey: "chicken_tikka",
      sortOrder: 2,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Reject invalid category & negative price
  await assertFails(
    menuRef.doc("bad_cat").set({
      userId: ALICE_UID,
      nameEn: "Pizza",
      nameUr: "پیزا",
      category: "PIZZA",
      fullPrice: 500,
      priceConfirmed: true,
      featuredSpecial: false,
      available: true,
      imageKey: "chicken_tikka",
      sortOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    menuRef.doc("chicken_karahi").update({
      fullPrice: -100,
      updatedAt: pastDate(500),
    })
  );

  // Owner can delete dish
  await assertSucceeds(menuRef.doc("chicken_karahi").delete());
});

test("Order lifecycle, status transitions, terminal locking, and email_verified admin guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders");
  const created = pastDate(10000);

  // Must start as PENDING
  await assertFails(
    ordersRef.doc("ord_skip").set({
      userId: ALICE_UID,
      orderNumber: "SH-1001",
      tableNumber: "Table 4",
      status: "SERVED",
      items: [{ itemId: "karahi", nameEn: "Chicken Karahi", nameUr: "چکن کڑاہی", portion: "FULL", unitPrice: 1400, quantity: 1 }],
      itemCount: 1,
      totalAmount: 1400,
      source: "QR_SCAN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid create
  await assertSucceeds(
    ordersRef.doc("ord_1").set({
      userId: ALICE_UID,
      orderNumber: "SH-1001",
      tableNumber: "Table 4",
      customerName: "Tariq Mahmood",
      notes: "Less spicy",
      status: "PENDING",
      items: [
        { itemId: "karahi", nameEn: "Chicken Karahi", nameUr: "چکن کڑاہی", portion: "FULL", unitPrice: 1400, quantity: 1 },
        { itemId: "naan", nameEn: "Roghni Naan", nameUr: "روغنی نان", portion: "FULL", unitPrice: 150, quantity: 4 },
      ],
      itemCount: 5,
      totalAmount: 2000,
      source: "QR_SCAN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Waiter transition: PENDING -> PREPARING -> READY -> SERVED
  await assertSucceeds(
    ordersRef.doc("ord_1").update({
      status: "PREPARING",
      assignedWaiterName: "Bilal Ahmed",
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    ordersRef.doc("ord_1").update({
      status: "READY",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    ordersRef.doc("ord_1").update({
      status: "SERVED",
      updatedAt: pastDate(2000),
    })
  );

  // Terminal state lock: non-admin cannot mutate SERVED order back to PREPARING
  await assertFails(
    ordersRef.doc("ord_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1000),
    })
  );

  // Spoofed unverified admin email cannot bypass terminal lock
  const spoofedDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "saadali891290@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofedDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      status: "PREPARING",
      updatedAt: pastDate(900),
    })
  );

  // Verified admin owner can adjust state if needed
  const verifiedAdminOwnerDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "saadali891290@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    verifiedAdminOwnerDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      status: "READY",
      updatedAt: pastDate(800),
    })
  );

  // Reject empty items array
  await assertFails(
    ordersRef.doc("ord_empty").set({
      userId: ALICE_UID,
      orderNumber: "SH-1002",
      tableNumber: "Table 1",
      status: "PENDING",
      items: [],
      itemCount: 1,
      totalAmount: 0,
      source: "MENU",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Waiter CRUD and validation checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const waitersRef = aliceDb.collection("users").doc(ALICE_UID).collection("waiters");
  const created = pastDate(8000);

  await assertSucceeds(
    waitersRef.doc("waiter_1").set({
      userId: ALICE_UID,
      name: "Kamran Ali",
      staffCode: "W-02",
      phone: "+92 312 5556677",
      shift: "FULL_DAY",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    waitersRef.doc("waiter_1").update({
      active: false,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    waitersRef.doc("waiter_bad").set({
      userId: ALICE_UID,
      name: "Bad Shift",
      staffCode: "W-03",
      shift: "MIDNIGHT",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(waitersRef.doc("waiter_1").delete());
});

test("Customer feedback allowed only for SERVED orders, enforces 1-5 rating, and is immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("orders").doc("ord_pending").set({
      userId: ALICE_UID,
      orderNumber: "SH-2001",
      tableNumber: "Table 2",
      status: "PENDING",
      items: [{ itemId: "karahi", nameEn: "Chicken Karahi", nameUr: "چکن کڑاہی", portion: "FULL", unitPrice: 1400, quantity: 1 }],
      itemCount: 1,
      totalAmount: 1400,
      source: "QR_SCAN",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("orders").doc("ord_served").set({
      userId: ALICE_UID,
      orderNumber: "SH-2002",
      tableNumber: "Table 5",
      status: "SERVED",
      items: [{ itemId: "biryani", nameEn: "Special Matka Biryani", nameUr: "سپیشل مٹکا بریانی", portion: "FULL", unitPrice: 2000, quantity: 1 }],
      itemCount: 1,
      totalAmount: 2000,
      source: "QR_SCAN",
      createdAt: created,
      updatedAt: created,
    });
  });

  const fbRef = aliceDb.collection("users").doc(ALICE_UID).collection("feedback");

  // Cannot rate a PENDING order
  await assertFails(
    fbRef.doc("ord_pending").set({
      userId: ALICE_UID,
      orderId: "ord_pending",
      orderNumber: "SH-2001",
      tableNumber: "Table 2",
      rating: 5,
      createdAt: pastDate(1000),
    })
  );

  // Cannot rate outside 1..5
  await assertFails(
    fbRef.doc("ord_served").set({
      userId: ALICE_UID,
      orderId: "ord_served",
      orderNumber: "SH-2002",
      tableNumber: "Table 5",
      rating: 6,
      createdAt: pastDate(1000),
    })
  );

  // Valid rating for SERVED order succeeds
  await assertSucceeds(
    fbRef.doc("ord_served").set({
      userId: ALICE_UID,
      orderId: "ord_served",
      orderNumber: "SH-2002",
      tableNumber: "Table 5",
      customerName: "Saad Ali",
      rating: 5,
      comment: "Amazing sizzling taste and fast table service!",
      itemsSummary: "1× Special Matka Biryani",
      createdAt: pastDate(1000),
    })
  );

  // Feedback is immutable (update denied)
  await assertFails(
    fbRef.doc("ord_served").update({ rating: 1 })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("feedback").get());

  // Owner list succeeds
  await assertSucceeds(fbRef.orderBy("createdAt", "desc").get());
});

