const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_ds_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Bootstrapped Admin (ds0617773@gmail.com verified) vs Spoofed Email & Non-Admin", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ds0617773@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "ds0617773@gmail.com",
    email_verified: false,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@campus.edu",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 4000);

  // Admin can publish campus notice
  await assertSucceeds(
    adminDb.collection("notices").doc("notice_1").set({
      title: "Annual Tech & Cultural Fest Registrations",
      body: "All verified clubs must submit event proposals by Friday.",
      category: "Fest",
      authorName: "Campus Admin",
      authorEmail: "ds0617773@gmail.com",
      visibility: "campus",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed unverified email and normal student cannot publish or delete notices
  await assertFails(
    spoofDb.collection("notices").doc("notice_spoof").set({
      title: "Fake Notice",
      body: "Should fail email_verified check.",
      category: "Urgent",
      authorName: "Spoof",
      authorEmail: "ds0617773@gmail.com",
      visibility: "campus",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(studentDb.collection("notices").doc("notice_1").delete());

  // Signed-in students can read campus notices with aligned query
  await assertSucceeds(
    studentDb.collection("notices").where("visibility", "==", "campus").get()
  );
});

test("Club verification & suspension restricted strictly to Admins", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ds0617773@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice creates a normal unverified club
  await assertSucceeds(
    aliceDb.collection("clubs").doc("ai_club").set({
      name: "Campus AI Lab",
      category: "Tech",
      tagline: "Machine learning research group",
      description: "Weekly paper reading and hands-on model training labs.",
      meetingSchedule: "Mondays • 5:00 PM",
      venue: "CS 204",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      memberUids: [ALICE_UID],
      memberCount: 1,
      visibility: "campus",
      bannerKey: "tech",
      verified: false,
      clubStatus: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-verify her club
  await assertFails(
    aliceDb.collection("clubs").doc("ai_club").update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can verify or suspend any club
  await assertSucceeds(
    adminDb.collection("clubs").doc("ai_club").update({
      verified: true,
      clubStatus: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
