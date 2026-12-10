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

function validProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    heroTitle: "الأمير تهارقا",
    highestUnlockedStage: 1,
    coins: 0,
    gems: 0,
    totalDeaths: 0,
    totalKills: 0,
    maxHeartsLevel: 0,
    spearPowerLevel: 0,
    dashMasteryLevel: 0,
    jabanaSpeedLevel: 0,
    nileShieldLevel: 0,
    amuletLuckLevel: 0,
    bossesDefeatedCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validStageRecord(stageNum) {
  const now = new Date(Date.now() - 1000);
  return {
    stageNumber: stageNum,
    cleared: true,
    stars: 3,
    bestTimeMs: 18500,
    deathsInStage: 4,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated user cannot read or write profiles or stage records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("stageRecords").doc("stage_001").get()
  );
});

test("Authenticated owner can create and partially update PlayerProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  await assertSucceeds(
    profileRef.update({
      coins: 450,
      highestUnlockedStage: 21,
      bossesDefeatedCount: 1,
      maxHeartsLevel: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject out-of-bounds stage (> 120)
  await assertFails(
    profileRef.update({
      highestUnlockedStage: 125,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Authenticated owner can create, list, and update stageRecords; cannot mutate stageNumber or add id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recordsCol = aliceDb.collection("users").doc(ALICE_UID).collection("stageRecords");

  // Empty list query succeeds
  await assertSucceeds(recordsCol.get());

  await assertSucceeds(recordsCol.doc("stage_001").set(validStageRecord(1)));

  await assertSucceeds(
    recordsCol.doc("stage_001").update({
      stars: 3,
      bestTimeMs: 14200,
      deathsInStage: 6,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    recordsCol.doc("stage_002").set({
      id: "stage_002",
      ...validStageRecord(2),
    })
  );

  // Reject changing immutable stageNumber
  await assertFails(
    recordsCol.doc("stage_001").update({
      stageNumber: 99,
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("stageRecords").doc("stage_001").set(validStageRecord(1));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ coins: 99999, updatedAt: new Date() }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("stageRecords").get());
});
