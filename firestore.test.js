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
const MOD_EMAIL = "BartuGund@gmail.com";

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

test("Unauthenticated user cannot read or write inventory or recipes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get());
  await assertFails(unauthDb.collection("recipes").where("visibility", "==", "public").get());
});

test("Owner can create, list, update, and delete inventory items; other user is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").set({
      userId: ALICE_UID,
      catalogId: "domates",
      name: "Domates",
      icon: "🍅",
      category: "Sebze",
      grams: 500,
      unitLabel: "gram",
      expiryDays: 7,
      addedAtMillis: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("inventory").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").update({ grams: 100 })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").update({
      grams: 350,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").delete());
});

test("Recipes visibility isolation and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("recipes").doc("rec_pub").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      name: "Mercimek Çorbası",
      icon: "🥣",
      description: "Klasik çorba",
      minutes: 30,
      servings: 4,
      visibility: "public",
      tags: ["çorba"],
      ingredients: [{ catalogId: "mercimek", name: "Kırmızı Mercimek", grams: 200, displayAmount: "1 su bardağı" }],
      steps: ["Mercimeği haşlayın."],
      likeCount: 0,
      commentCount: 0,
      madeCount: 0,
      ratingCount: 0,
      ratingSum: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("recipes").doc("rec_priv").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      name: "Gizli Tarif",
      icon: "🍲",
      description: "Özel",
      minutes: 20,
      servings: 2,
      visibility: "private",
      tags: ["ana yemek"],
      ingredients: [{ name: "Patates", grams: 300, displayAmount: "300g" }],
      steps: ["Pişir."],
      likeCount: 0,
      commentCount: 0,
      madeCount: 0,
      ratingCount: 0,
      ratingSum: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("recipes").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("recipes").get());
  await assertFails(bobDb.collection("recipes").doc("rec_priv").get());
  await assertSucceeds(aliceDb.collection("recipes").where("authorId", "==", ALICE_UID).get());
});

test("Moderator verification and report handling obey verified email & state transitions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedModDb = testEnv.authenticatedContext("spoof_mod", { email: MOD_EMAIL, email_verified: false }).firestore();
  const realModDb = testEnv.authenticatedContext("real_mod", { email: MOD_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("cooks").doc("cook_1").set({
      recipeId: "rec_pub",
      recipeName: "Mercimek Çorbası",
      recipeAuthorId: BOB_UID,
      userId: ALICE_UID,
      userName: "Alice",
      note: "Harika oldu",
      verification: "bekliyor",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("cooks").doc("cook_1").update({
      verification: "onaylandi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    spoofedModDb.collection("cooks").doc("cook_1").update({
      verification: "onaylandi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    realModDb.collection("cooks").doc("cook_1").update({
      verification: "onaylandi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
