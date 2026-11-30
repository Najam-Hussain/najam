const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_najam_001";
const ADMIN_EMAIL = "najamhussain662526@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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
  await assertFails(unauthDb.collection("categories").where("active", "==", true).get());
  await assertFails(unauthDb.collection("products").where("published", "==", true).get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing attack without email_verified=true is rejected for admin ops", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = pastDate();
  await assertFails(
    spoofDb.collection("categories").doc("cat_hoodies").set({
      name: "Hoodies",
      slug: "hoodies",
      displayOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin can create/update/delete categories and products; customers can only read active/published", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = pastDate();

  // Admin creates category
  await assertSucceeds(
    adminDb.collection("categories").doc("cat_hoodies").set({
      name: "Hoodies",
      slug: "hoodies",
      description: "Heavyweight streetwear hoodies",
      displayOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot create category
  await assertFails(
    aliceDb.collection("categories").doc("cat_hack").set({
      name: "Hacked",
      slug: "hacked",
      displayOrder: 2,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer filtered query on active categories succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("categories").where("active", "==", true).get());
  await assertFails(aliceDb.collection("categories").get());

  // Admin creates published product referencing valid category
  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set({
      name: "Premium Black Hoodie",
      description: "480gsm cotton fleece hoodie.",
      categoryId: "cat_hoodies",
      categoryName: "Hoodies",
      regularPrice: 3500,
      salePrice: 3100,
      images: ["https://example.com/hoodie.jpg"],
      sizes: ["M", "L", "XL"],
      colors: ["Black", "Grey"],
      stock: 25,
      featured: true,
      bestSeller: true,
      published: true,
      soldCount: 0,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates unpublished draft
  await assertSucceeds(
    adminDb.collection("products").doc("prod_draft").set({
      name: "Draft Sweatshirt",
      description: "Coming soon.",
      categoryId: "cat_hoodies",
      categoryName: "Hoodies",
      regularPrice: 2800,
      images: ["https://example.com/draft.jpg"],
      sizes: ["L"],
      colors: ["Black"],
      stock: 10,
      featured: false,
      bestSeller: false,
      published: false,
      soldCount: 0,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow update with @DocumentId `id` field must fail
  await assertFails(
    adminDb.collection("products").doc("prod_shadow").set({
      id: "prod_shadow",
      name: "Shadow Hoodie",
      description: "Bad payload",
      categoryId: "cat_hoodies",
      categoryName: "Hoodies",
      regularPrice: 3500,
      images: ["https://example.com/hoodie.jpg"],
      sizes: ["M"],
      colors: ["Black"],
      stock: 5,
      featured: false,
      bestSeller: false,
      published: true,
      soldCount: 0,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer can read published product and filtered published list, cannot read draft or unfiltered list
  await assertSucceeds(aliceDb.collection("products").doc("prod_1").get());
  await assertSucceeds(aliceDb.collection("products").where("published", "==", true).get());
  await assertFails(aliceDb.collection("products").doc("prod_draft").get());
  await assertFails(aliceDb.collection("products").get());

  // Customer cannot mutate product price or delete product
  await assertFails(aliceDb.collection("products").doc("prod_1").update({ regularPrice: 1, updatedAt: pastDate(1000) }));
  await assertFails(aliceDb.collection("products").doc("prod_1").delete());

  // Customer checkout stock decrement (valid delta) succeeds, while negative stock or price tampering fails
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      stock: 23,
      soldCount: 2,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      stock: 30,
      soldCount: 2,
      updatedAt: pastDate(500),
    })
  );
});

test("Cart, wishlist, profile, and orders enforce strict user isolation and admin controls", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate();

  // Alice profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("users").get());

  // Alice cart & wishlist
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").set({
      productId: "prod_1",
      productName: "Premium Black Hoodie",
      productImage: "https://example.com/hoodie.jpg",
      unitPrice: 3500,
      regularPrice: 3500,
      size: "L",
      color: "Black",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_1").set({
      productId: "prod_1",
      productName: "Premium Black Hoodie",
      productImage: "https://example.com/hoodie.jpg",
      regularPrice: 3500,
      categoryName: "Hoodies",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());

  // Alice creates COD order
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").set({
      userId: ALICE_UID,
      orderNumber: "NJM-1001",
      customerName: "Alice Khan",
      phone: "03001234567",
      city: "Lahore",
      deliveryAddress: "Street 12, DHA Phase 5",
      paymentMethod: "COD",
      status: "Pending",
      items: [
        {
          productId: "prod_1",
          productName: "Premium Black Hoodie",
          productImage: "https://example.com/hoodie.jpg",
          size: "L",
          color: "Black",
          unitPrice: 3500,
          quantity: 1,
          lineTotal: 3500,
        },
      ],
      subtotal: 3500,
      deliveryFee: 200,
      totalAmount: 3700,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's order or query unfiltered orders
  await assertFails(bobDb.collection("orders").doc("order_1").get());
  await assertFails(bobDb.collection("orders").get());
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());

  // Customer cannot self-confirm order; Admin can update status
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "Delivered",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      status: "Confirmed",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("orders").get());
});
