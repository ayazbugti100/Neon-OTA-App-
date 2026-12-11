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

test("Unauthenticated user: cannot read or write ota_configs or ota_items", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ota_items").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").set({
      userId: ALICE_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 3,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon OTA App",
      notice: "Unauthorized write",
      themeColor: "#00F3FF",
      newFeatureEnabled: true,
      newFeatureTitle: "Google Smart Video & Concept Engine",
      newFeatureDesc: "Desc",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Google OTA v3 create, partial update, and invalid field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const configRef = aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config");

  await assertSucceeds(
    configRef.set({
      userId: ALICE_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 3,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon OTA App",
      notice: "Google की तरफ से नया फीचर अपडेट आया है! Firebase OTA से सिंक हो रहा है।",
      themeColor: "#00F3FF",
      newFeatureEnabled: true,
      newFeatureTitle: "Google Smart Video & Concept Engine",
      newFeatureDesc: "यह अपडेट बिना नया APK डाउनलोड किए OTA के ज़रिए लाइव सिंक हुआ है।",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    configRef.update({
      version: 4,
      fromGoogle: true,
      notice: "Live v4 OTA Update pushed!",
      themeColor: "#00FF88",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid hex color
  await assertFails(
    configRef.update({
      themeColor: "not-a-hex",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    configRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("future_cfg").set({
      userId: ALICE_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 3,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon OTA App",
      notice: "Future",
      themeColor: "#00F3FF",
      newFeatureEnabled: false,
      newFeatureTitle: "",
      newFeatureDesc: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra ghost field (id) on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ghost_cfg").set({
      id: "ghost_cfg",
      userId: ALICE_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 3,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon OTA App",
      notice: "Ghost",
      themeColor: "#00F3FF",
      newFeatureEnabled: false,
      newFeatureTitle: "",
      newFeatureDesc: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner: valid OtaItem create, query, partial update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const itemsCol = aliceDb.collection("users").doc(ALICE_UID).collection("ota_items");

  await assertSucceeds(
    itemsCol.doc("item_1").set({
      userId: ALICE_UID,
      title: "Live OTA Sync Active",
      desc: "Remote backend से डेटा रियल-टाइम आ रहा है।",
      tag: "SYNC",
      enabled: true,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(itemsCol.orderBy("sortOrder", "asc").get());

  await assertSucceeds(
    itemsCol.doc("item_1").update({
      title: "Live OTA Sync Updated",
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    itemsCol.doc("item_1").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(itemsCol.doc("item_1").delete());
});

test("Cross-user isolation: Alice cannot read or modify Bob's OTA config or items", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const now = new Date(Date.now() - 10000);
    await db.collection("users").doc(BOB_UID).collection("ota_configs").doc("ota_config").set({
      userId: BOB_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 3,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Bob OTA",
      notice: "Private",
      themeColor: "#BC13FE",
      newFeatureEnabled: true,
      newFeatureTitle: "Secret",
      newFeatureDesc: "Secret desc",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).collection("ota_items").doc("bob_item").set({
      userId: BOB_UID,
      title: "Bob Card",
      desc: "Private",
      tag: "CORE",
      enabled: true,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("ota_configs").doc("ota_config").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("ota_configs").doc("ota_config").update({
    appTitle: "Hijacked",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("ota_items").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("ota_items").doc("bob_item").delete());
});
