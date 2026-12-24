const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const pastTs = (ms = 5000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write any NEXUS AI collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE}/channel_profile`).get());
  await assertFails(db.collection(`users/${ALICE}/agents`).get());
  await assertFails(db.collection(`users/${ALICE}/production_jobs`).get());
  await assertFails(
    db.doc(`users/${ALICE}/channel_profile/active`).set({
      userId: ALICE,
      channelName: "Evil",
      automationState: "RUNNING",
      dailyTargetShorts: 2,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("Owner can create and partially update channel_profile with immutable fields guarded", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const created = pastTs(10000);
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/channel_profile/active`).set({
      userId: ALICE,
      channelName: "Nexus Stories",
      channelHandle: "@nexusstories",
      selectedNiche: "Mystery",
      contentLanguage: "English",
      automationState: "IDLE",
      dailyTargetShorts: 2,
      autoPublishEnabled: false,
      autoCommentReplyEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/channel_profile/active`).update({
      automationState: "RUNNING",
      activeTaskSummary: "Running Research Agent",
      updatedAt: pastTs(1000),
    })
  );
  // Reject createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE}/channel_profile/active`).update({
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );
  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE}/channel_profile/active`).update({
      isAdmin: true,
      updatedAt: pastTs(500),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE}/channel_profile/active`).update({
      automationState: "PAUSED",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE}/production_jobs/job_1`).set({
      userId: ALICE,
      topic: "Lost City of Light",
      format: "SHORT_9_16",
      language: "English",
      status: "QUEUED",
      progressPercent: 0,
      retryCount: 0,
      createdAt: pastTs(10000),
      updatedAt: pastTs(10000),
    });
  });
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.doc(`users/${ALICE}/production_jobs/job_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE}/production_jobs`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE}/production_jobs/job_1`).update({ status: "FAILED", updatedAt: pastTs(500) })
  );
});

test("Owner can manage all 22 agent documents and production jobs matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const created = pastTs(8000);
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/agents/main_intelligence`).set({
      userId: ALICE,
      agentKey: "main_intelligence",
      displayName: "Main Intelligence Agent",
      roleSummary: "Central orchestrator",
      groupName: "Core",
      status: "WAITING",
      lastTask: "",
      lastOutput: "",
      lastError: "",
      runCount: 0,
      errorCount: 0,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject invalid @DocumentId 'id' inside document body
  await assertFails(
    aliceDb.doc(`users/${ALICE}/production_jobs/job_bad`).set({
      id: "job_bad",
      userId: ALICE,
      topic: "Bad ID Field",
      format: "SHORT_9_16",
      language: "English",
      status: "QUEUED",
      progressPercent: 0,
      retryCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject retryCount > 5
  await assertFails(
    aliceDb.doc(`users/${ALICE}/production_jobs/job_retry`).set({
      userId: ALICE,
      topic: "Too Many Retries",
      format: "SHORT_9_16",
      language: "English",
      status: "RETRYING",
      progressPercent: 10,
      retryCount: 6,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Valid job + list query
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/production_jobs/job_valid`).set({
      userId: ALICE,
      topic: "Secret of the Ocean Trench",
      niche: "Documentary",
      format: "SHORT_9_16",
      language: "Urdu",
      status: "QUEUED",
      progressPercent: 0,
      retryCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/production_jobs`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/research_findings`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/memories`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/assistant_messages`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/daily_reports`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/error_logs`).get());
});
