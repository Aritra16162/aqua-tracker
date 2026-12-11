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

test("Unauthenticated user cannot read or write any AquaTrack collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/water_intake`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/water_intake/entry_1`).set({
      userId: ALICE_UID,
      quantityMl: 250,
      date: "2026-12-11",
      timestampMillis: Date.now(),
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid water_intake create, partial update, and delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_1`).set({
      userId: ALICE_UID,
      quantityMl: 500,
      date: "2026-12-11",
      timestampMillis: Date.now(),
      note: "Morning glass",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_1`).update({
      quantityMl: 750,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List query succeeds for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/water_intake`).get());

  // Negative quantity fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_bad`).set({
      userId: ALICE_UID,
      quantityMl: -100,
      date: "2026-12-11",
      timestampMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Extra @DocumentId id field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_id_bad`).set({
      id: "intake_id_bad",
      userId: ALICE_UID,
      quantityMl: 250,
      date: "2026-12-11",
      timestampMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/water_intake/intake_1`).delete());
});

test("Cross-user isolation: Bob cannot read or write Alice's hydration data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/preferences`).set({
      userId: ALICE_UID,
      userName: "Alice",
      dailyGoalMl: 2400,
      preferredUnit: "ML",
      reminderEnabled: true,
      reminderPaused: false,
      reminderStartTime: "08:00",
      reminderEndTime: "21:00",
      reminderIntervalMinutes: 90,
      wakeUpTime: "07:00",
      sleepTime: "22:30",
      themeMode: "SYSTEM",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/preferences`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/water_intake`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/plant/progress`).set({
      userId: ALICE_UID,
      currentStage: 6,
      growthPoints: 2000,
      lastUpdatedMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner: plant progress, achievements, and focus sessions work with schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/plant/progress`).set({
      userId: ALICE_UID,
      currentStage: 2,
      growthPoints: 120,
      lastUpdatedMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/achievements/first_drop`).set({
      userId: ALICE_UID,
      achievementName: "First Drop",
      description: "Log your very first glass of water.",
      points: 25,
      unlocked: true,
      unlockedDate: "2026-12-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/focus_sessions/focus_1`).set({
      userId: ALICE_UID,
      mode: "STUDY",
      durationMinutes: 45,
      startTimeMillis: Date.now() - 1000,
      endTimeMillis: Date.now(),
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
