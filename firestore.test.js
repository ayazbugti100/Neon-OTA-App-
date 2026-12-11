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
const CHARLIE_UID = "charlie_789";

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

test("OTA: Unauthenticated and cross-user access denied; owner v4 Neon Chat OTA succeeds", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").set({
      userId: ALICE_UID,
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 4,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon Chat",
      notice: "Google OTA v4 सिंक हो गया!",
      themeColor: "#1565C0",
      newFeatureEnabled: true,
      newFeatureTitle: "Neon Chat: Live Sync, Photos, Voice & Call",
      newFeatureDesc: "Live device sync",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Simulate stale v3 Unknown Mirror mismatch doc, then repair & upgrade to verified v4 Neon Chat
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").update({
      fromGoogle: false,
      signature: "UNTRUSTED-EXTERNAL-SIG-999",
      source: "Unknown Mirror",
      version: 3,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").update({
      otaEnabled: true,
      syncChannel: "firebase-realtime-ota",
      fromGoogle: true,
      provider: "Google",
      version: 4,
      signature: "GOOGLE-OTA-FEATURE-UPDATE-SIG-01",
      source: "Google AI Studio",
      appTitle: "Neon Chat",
      notice: "Google OTA v4 सिंक हो गया!",
      themeColor: "#1565C0",
      newFeatureEnabled: true,
      newFeatureTitle: "Neon Chat: Live Sync, Photos, Voice & Call",
      newFeatureDesc: "Live device sync",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_items").doc("starter_1").set({
      userId: ALICE_UID,
      title: "Google Smart Video & Concept Engine",
      desc: "v3",
      tag: "GOOGLE V3",
      enabled: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ota_items").doc("starter_1").update({
      title: "Neon Chat v4: Live Device Sync",
      desc: "Updated to v4",
      tag: "GOOGLE V4",
      enabled: true,
      sortOrder: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ota_configs").doc("ota_config").get());
});

test("Username & Profile: claim unique username, reject hijacking, allow exact lookup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_neon",
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_neon").set({
      userId: ALICE_UID,
      username: "alice_neon",
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can look up Alice by exact username or UID, but cannot list all users or usernames
  await assertSucceeds(bobDb.collection("usernames").doc("alice_neon").get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("usernames").get());
  await assertFails(bobDb.collection("users").get());

  // Bob cannot hijack Alice's username
  await assertFails(
    bobDb.collection("usernames").doc("alice_neon").update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Chat & Messages: Alice and Bob exchange Hi/Photo/Voice; Charlie blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const participants = [ALICE_UID, BOB_UID];

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: participants,
      participantLabelA: "@alice_neon",
      participantLabelB: "@bob_neon",
      lastMessage: "Hi",
      lastMessageType: "TEXT",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends "Hi"
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      chatId,
      senderId: ALICE_UID,
      senderUsername: "@alice_neon",
      participantIds: participants,
      type: "TEXT",
      text: "Hi",
      mediaBase64: "",
      durationSec: 0,
      createdAt: now,
    })
  );

  // Bob reads messages with matching array-contains filter
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Unfiltered message query fails
  await assertFails(bobDb.collection("chats").doc(chatId).collection("messages").get());

  // Charlie cannot read chat or inject message
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_evil").set({
      chatId,
      senderId: CHARLIE_UID,
      senderUsername: "@charlie",
      participantIds: [ALICE_UID, CHARLIE_UID],
      type: "TEXT",
      text: "Intruder",
      mediaBase64: "",
      durationSec: 0,
      createdAt: now,
    })
  );
});

test("Call Signaling: Alice calls Bob, Bob connects and ends; terminal state locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      chatId: `${ALICE_UID}_${BOB_UID}`,
      callerId: ALICE_UID,
      callerUsername: "@alice_neon",
      calleeId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "RINGING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob listens for calls with participantIds filter
  await assertSucceeds(
    bobDb.collection("calls").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "CONNECTED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Alice ends
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      status: "ENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locked: cannot reopen ENDED call
  await assertFails(
    bobDb.collection("calls").doc("call_1").update({
      status: "RINGING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie blocked
  await assertFails(charlieDb.collection("calls").doc("call_1").get());
});
