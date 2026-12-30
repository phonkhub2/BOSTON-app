const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const OWNER_EMAIL = "sunil.msc1974@gmail.com";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
}

function unverifiedOwnerDb() {
  return testEnv.authenticatedContext("spoof_999", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
}

function userDb(uid) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
  }).firestore();
}

test("Unauthenticated users are completely blocked", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("profiles").get());
  await assertFails(db.collection("rooms").get());
  await assertFails(db.collection("invites").doc("BOSTON_1234").get());
  await assertFails(db.collection("secrets").doc(ALICE_UID).get());
});

test("Email spoofing cannot gain owner privileges", async () => {
  const db = unverifiedOwnerDb();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    db.collection("invites").doc("BOSTON_9999").set({
      code: "BOSTON_9999",
      label: "Spoof",
      active: true,
      redeemedByUid: "",
      redeemedByName: "",
      createdByUid: "spoof_999",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Profile creation, immutable displayName, and PII secrets isolation", async () => {
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  const owner = ownerDb();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "NightDrift",
      bio: "808 mode",
      avatarPreset: 1,
      accentTheme: "CRIMSON",
      role: "MEMBER",
      onlineStatus: "ONLINE",
      inviteCodeUsed: "BOSTON_1234",
      banned: false,
      vaultReady: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot self-promote to OWNER
  await assertFails(
    bob.collection("profiles").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "FakeOwner",
      accentTheme: "CYAN",
      role: "OWNER",
      banned: false,
      vaultReady: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot rename after first login
  await assertFails(
    alice.collection("profiles").doc(ALICE_UID).update({
      displayName: "NewName",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user CAN update bio and accent
  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).update({
      bio: "bass boosted",
      accentTheme: "VIOLET",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner CAN rename anyone
  await assertSucceeds(
    owner.collection("profiles").doc(ALICE_UID).update({
      displayName: "DriftKing",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Private secrets isolated strictly to self and owner
  await assertSucceeds(
    alice.collection("secrets").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      passwordHash: "hash_abc",
      passwordSalt: "salt_xyz",
      dob: "2002-05-14",
      darkMode: true,
      notificationsEnabled: true,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("secrets").doc(ALICE_UID).get());
  await assertSucceeds(owner.collection("secrets").doc(ALICE_UID).get());
});

test("Owner invite generation and single-use user redemption", async () => {
  const owner = ownerDb();
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    owner.collection("invites").doc("BOSTON_1234").set({
      code: "BOSTON_1234",
      label: "VIP Squad",
      active: true,
      redeemedByUid: "",
      redeemedByName: "",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-owner cannot list all invites
  await assertFails(alice.collection("invites").get());

  // Non-owner can fetch specific invite code & redeem once
  await assertSucceeds(alice.collection("invites").doc("BOSTON_1234").get());
  await assertSucceeds(
    alice.collection("invites").doc("BOSTON_1234").update({
      active: false,
      redeemedByUid: ALICE_UID,
      redeemedByName: "NightDrift",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Second user cannot reuse redeemed code
  await assertFails(
    bob.collection("invites").doc("BOSTON_1234").update({
      active: false,
      redeemedByUid: BOB_UID,
      redeemedByName: "Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms visibility, private message isolation, and owner override", async () => {
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  const owner = ownerDb();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("rooms").doc("room_priv").set({
      name: "Midnight Vault",
      description: "Private phonk lounge",
      privacy: "PRIVATE",
      creatorUid: ALICE_UID,
      creatorName: "NightDrift",
      passwordHash: "hash123",
      passwordSalt: "salt123",
      participantUids: [ALICE_UID],
      participantNames: ["NightDrift"],
      moderatorUids: [ALICE_UID],
      bannedUids: [],
      announcement: "Welcome",
      slowModeSec: 0,
      lastMessagePreview: "",
      messageCount: 0,
      accentTheme: "CRIMSON",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Everybody can see private rooms & participant names
  await assertSucceeds(bob.collection("rooms").get());

  // Alice writes an encrypted message
  await assertSucceeds(
    alice.collection("rooms").doc("room_priv").collection("messages").doc("msg_1").set({
      roomId: "room_priv",
      roomPrivacy: "PRIVATE",
      senderUid: ALICE_UID,
      senderName: "NightDrift",
      senderRole: "MEMBER",
      senderAccent: "CRIMSON",
      msgType: "TEXT",
      cipherText: "BASE64CIPHERTEXT==",
      iv: "1234567890AB==",
      cipherTag: "AES256",
      memberUids: [ALICE_UID],
      createdAt: now,
    })
  );

  // Bob cannot read private messages unless in memberUids
  await assertFails(
    bob.collection("rooms").doc("room_priv").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    bob.collection("rooms").doc("room_priv").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Alice and Owner CAN query private messages
  await assertSucceeds(
    alice.collection("rooms").doc("room_priv").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    owner.collection("rooms").doc("room_priv").collection("messages").get()
  );
});

test("Notifications strictly scoped to target user and owner", async () => {
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("notifications").doc(BOB_UID).collection("items").doc("n1").set({
      targetUid: BOB_UID,
      title: "New drop",
      body: "Message in room",
      kind: "MESSAGE",
      roomId: "room_1",
      read: false,
      senderUid: ALICE_UID,
      createdAt: now,
    })
  );

  await assertFails(alice.collection("notifications").doc(BOB_UID).collection("items").get());
  await assertSucceeds(bob.collection("notifications").doc(BOB_UID).collection("items").get());
  await assertSucceeds(
    bob.collection("notifications").doc(BOB_UID).collection("items").doc("n1").update({ read: true })
  );
});
