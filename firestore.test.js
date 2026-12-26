const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SHOP_A = "owner_alice_123";
const SHOP_B = "owner_bob_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function baseShopSettings(ownerId, ts) {
  return {
    ownerId,
    shopName: "HAUSMAN BARBER",
    tagline: "Choose Your Style. Join the Queue. Get Fresh.",
    address: "Port Moresby, PNG",
    phone: "+675 7000 0000",
    openingHours: "8:00 AM - 7:00 PM",
    currencyCode: "PGK",
    currencySymbol: "K",
    receiptFooter: "Thank you for visiting Hausman Barber.",
    queuePrefix: "Q",
    nextQueueNumber: 1,
    nextReceiptNumber: 1,
    kioskPin: "",
    acceptCash: true,
    acceptCard: true,
    acceptMobile: true,
    acceptPayAtReception: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function baseOrder(ts) {
  return {
    queueNumber: "Q001",
    queueSequence: 1,
    queuePosition: 1,
    customerName: "John Kila",
    customerPhone: "+675 7123 4567",
    customerId: "",
    haircutId: "cut_1",
    haircutName: "Skin Fade",
    haircutPrice: 40,
    durationMinutes: 30,
    addonIds: ["addon_1"],
    addonNames: ["Beard Trim"],
    addonTotal: 15,
    totalAmount: 55,
    preferredBarberId: "",
    preferredBarberName: "Any Available Barber",
    assignedBarberId: "",
    assignedBarberName: "",
    paymentMethod: "CARD",
    paymentStatus: "PENDING",
    paymentReference: "",
    receiptNumber: "",
    serviceStatus: "NEW_REQUEST",
    estimatedWaitMinutes: 30,
    notes: "",
    dateKey: "2026-12-25",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any shop data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).set(baseShopSettings(SHOP_A, ts)));
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("orders").get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").set(baseOrder(ts)));
});

test("Owner can create and update shop settings; cross-user and extra keys fail", async () => {
  const aliceDb = testEnv.authenticatedContext(SHOP_A).firestore();
  const bobDb = testEnv.authenticatedContext(SHOP_B).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).set(baseShopSettings(SHOP_A, ts)));
  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).update({
      shopName: "HAUSMAN BARBER PNG",
      nextQueueNumber: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("shops").doc(SHOP_A).get());
  await assertFails(bobDb.collection("shops").doc(SHOP_A).update({ shopName: "Hacked", updatedAt: ts }));

  // Immutable ownerId / createdAt rejected
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).update({ ownerId: SHOP_B, updatedAt: ts }));
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).update({ createdAt: new Date(Date.now() - 100), updatedAt: ts }));

  // Extra ghost field rejected
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).update({ isAdmin: true, updatedAt: ts }));
  // Future timestamp rejected
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).update({ shopName: "Future", updatedAt: new Date(Date.now() + 120000) }));
});

test("Orders: valid create, status & payment updates, and negative guards", async () => {
  const aliceDb = testEnv.authenticatedContext(SHOP_A).firestore();
  const bobDb = testEnv.authenticatedContext(SHOP_B).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").set(baseOrder(ts)));
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("orders").get());

  // Confirm payment & mark in progress
  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      serviceStatus: "IN_PROGRESS",
      paymentStatus: "PAID",
      paymentReference: "EFTPOS-8821",
      receiptNumber: "HB-0001",
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid enum rejected
  await assertFails(
    aliceDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      paymentStatus: "AUTO_APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable queueNumber mutation rejected
  await assertFails(
    aliceDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      queueNumber: "Q999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // @DocumentId 'id' inside map rejected on create
  await assertFails(
    aliceDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_2").set({
      id: "ord_2",
      ...baseOrder(ts),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("shops").doc(SHOP_A).collection("orders").get());
});

test("Catalog, barbers, customers, and staff CRUD match Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(SHOP_A).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("haircuts").doc("cut_low_fade").set({
      name: "Low Fade",
      category: "Fades",
      description: "Clean low gradient fade.",
      price: 35,
      durationMinutes: 25,
      imageKey: "img_style_fade",
      active: true,
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("addons").doc("addon_beard").set({
      name: "Beard Trim",
      description: "Precision sculpt and razor line.",
      price: 15,
      durationMinutes: 15,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("barbers").doc("barber_1").set({
      name: "Marcus Kila",
      specialty: "Skin Fades & Beard",
      phone: "+675 7011 2233",
      availability: "AVAILABLE",
      avatarKey: "img_style_beard",
      customersServed: 0,
      totalRevenue: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("customers").doc("cust_1").set({
      name: "Peter Nori",
      phone: "+675 7222 3344",
      preferredBarberId: "barber_1",
      preferredBarberName: "Marcus Kila",
      lastHaircutName: "Low Fade",
      visitCount: 1,
      totalSpent: 35,
      notes: "Prefers #1 guard on sides",
      lastVisitDateKey: "2026-12-25",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("shops").doc(SHOP_A).collection("staff").doc("staff_1").set({
      name: "Sarah Tau",
      role: "RECEPTIONIST",
      email: "sarah@hausmanbarber.pg",
      pinCode: "1234",
      linkedBarberId: "",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("haircuts").get());
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("addons").get());
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("barbers").get());
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("customers").get());
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("staff").get());
});

test("Feedback: valid create, immutable reviews, rating bounds, and duplicate prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(SHOP_A).firestore();
  const bobDb = testEnv.authenticatedContext(SHOP_B).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  const validFeedback = {
    orderId: "ord_1",
    queueNumber: "Q001",
    customerName: "John Kila",
    barberId: "barber_1",
    barberName: "Marcus Kila",
    haircutId: "cut_1",
    haircutName: "Skin Fade",
    serviceDateKey: "2026-12-25",
    overallRating: 5,
    haircutQualityRating: 5,
    barberServiceRating: 4,
    customerServiceRating: 5,
    wouldRecommend: true,
    comment: "Sharp fade and great service!",
    sourceType: "ORDER_QR",
    createdAt: ts,
  };

  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_1").set(validFeedback));
  await assertSucceeds(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").get());

  // Duplicate review with same orderId rejected
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_1").set(validFeedback));
  // Updating submitted review rejected (immutable)
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_1").update({ overallRating: 1 }));
  // Out-of-range rating rejected
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_2").set({ ...validFeedback, overallRating: 6 }));
  await assertFails(aliceDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_3").set({ ...validFeedback, haircutQualityRating: 0 }));
  // Cross-user and unauthenticated denied
  await assertFails(bobDb.collection("shops").doc(SHOP_A).collection("feedback").get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("feedback").doc("ord_4").set(validFeedback));
});
