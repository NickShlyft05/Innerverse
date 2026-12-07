const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated users cannot read or write any user profile or subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      birthTimeUnknown: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("Owner can create and partially update profile; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      preferredName: "Lyra",
      pronouns: "she/they",
      birthDateIso: "1996-11-08",
      birthTimeUnknown: true,
      interests: "Astronomy, philosophy",
      explorationGoals: "Hold uncertainty calmly",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredName: "Lyra Nova",
      updatedAt: updated,
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Ghost field rejected (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profile, memories, and responses", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      preferredName: "Alice",
      birthTimeUnknown: true,
      createdAt: created,
      updatedAt: created,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .set({
        userId: ALICE_UID,
        category: "Intention",
        content: "Stay curious under uncertainty.",
        source: "COMPANION_CHAT",
        evidence: "Saved from chat",
        confidenceLabel: "EXPLICIT_FACT",
        confirmed: true,
        privacyLevel: "COMPANION_CONTEXT",
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .update({ content: "Tampered", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Confirmed non-private memories succeed; unconfirmed or PRIVATE_DEVICE_ONLY memories are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_10")
      .set({
        userId: ALICE_UID,
        category: "Reflection",
        content: "Morning walks clarify complex decisions.",
        source: "GEMINI_PROPOSED",
        evidence: "User confirmed after Companion exchange",
        confidenceLabel: "EMERGING_SIGNAL",
        confirmed: true,
        privacyLevel: "COMPANION_CONTEXT",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Unconfirmed memory cannot sync to cloud
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_11")
      .set({
        userId: ALICE_UID,
        category: "Reflection",
        content: "Candidate not yet approved",
        source: "GEMINI_PROPOSED",
        evidence: "Candidate",
        confidenceLabel: "EARLY_HYPOTHESIS",
        confirmed: false,
        privacyLevel: "COMPANION_CONTEXT",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Device-only private memory cannot sync to cloud
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_12")
      .set({
        userId: ALICE_UID,
        category: "Private",
        content: "Keep strictly on device",
        source: "USER_MANUAL",
        evidence: "Manual",
        confidenceLabel: "EXPLICIT_FACT",
        confirmed: true,
        privacyLevel: "PRIVATE_DEVICE_ONLY",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Owner can list own subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("Responses and hypotheses mirror Kotlin schemas and enforce enum and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("responses")
      .doc("resp_1")
      .set({
        userId: ALICE_UID,
        questionId: "cur_01",
        dimension: "CURIOSITY",
        questionType: "MULTIPLE_CHOICE",
        promptSnapshot: "When an unfamiliar topic catches your attention...",
        answerText: "Follow five connected rabbit holes",
        normalizedScore: 0.9,
        answeredAtMillis: Date.now() - 5000,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hypotheses")
      .doc("CURIOSITY")
      .set({
        userId: ALICE_UID,
        dimension: "CURIOSITY",
        title: "Curiosity: Wide exploration",
        interpretation: "Responses suggest breadth-first curiosity.",
        supportingEvidence: "Based on 2 responses in Curiosity & Inquiry.",
        uncertaintyNote: "Tentative early signal, subject to change.",
        confidenceLabel: "EARLY_HYPOTHESIS",
        responseCount: 2,
        spectrumScore: 0.85,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Invalid dimension rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hypotheses")
      .doc("INVALID")
      .set({
        userId: ALICE_UID,
        dimension: "NON_EXISTENT",
        title: "Bad",
        interpretation: "Bad",
        supportingEvidence: "Bad",
        uncertaintyNote: "Bad",
        confidenceLabel: "EARLY_HYPOTHESIS",
        responseCount: 1,
        spectrumScore: 0.5,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Owner list queries succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("responses").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hypotheses").get()
  );
});

test("Batched sync creates new docs and updates existing docs via SetOptions.merge() while preserving immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const respRef = userRef.collection("responses").doc("resp_101");
  const memRef = userRef.collection("memories").doc("mem_101");
  const hypRef = userRef.collection("hypotheses").doc("STRUCTURE");

  // Batch 1: atomic initial create across profile + all 3 subcollections
  const createBatch = aliceDb.batch();
  createBatch.set(userRef, {
    userId: ALICE_UID,
    preferredName: "Lyra",
    birthTimeUnknown: true,
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(respRef, {
    userId: ALICE_UID,
    questionId: "str_01",
    dimension: "STRUCTURE",
    questionType: "RATING_SCALE",
    promptSnapshot: "How helpful are structured routines?",
    answerText: "4 / 5 — Mostly structured",
    normalizedScore: 0.75,
    answeredAtMillis: Date.now() - 8000,
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(memRef, {
    userId: ALICE_UID,
    category: "Rhythm",
    content: "Calm mornings help anchor deep work.",
    source: "USER_MANUAL",
    evidence: "Added manually",
    confidenceLabel: "EXPLICIT_FACT",
    confirmed: true,
    privacyLevel: "COMPANION_CONTEXT",
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(hypRef, {
    userId: ALICE_UID,
    dimension: "STRUCTURE",
    title: "Structure: Gentle scaffolding",
    interpretation: "Prefers light structure without rigid timetables.",
    supportingEvidence: "1 rating response in Structure.",
    uncertaintyNote: "Early tentative signal.",
    confidenceLabel: "EARLY_HYPOTHESIS",
    responseCount: 1,
    spectrumScore: 0.75,
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(createBatch.commit());

  // Batch 2: atomic merge updates omitting immutable userId & createdAt
  const mergeBatch = aliceDb.batch();
  mergeBatch.set(
    userRef,
    { preferredName: "Lyra Star", updatedAt: updated },
    { merge: true }
  );
  mergeBatch.set(
    respRef,
    { answerText: "5 / 5 — High structure", normalizedScore: 1.0, updatedAt: updated },
    { merge: true }
  );
  mergeBatch.set(
    memRef,
    { content: "Calm mornings consistently anchor deep work.", updatedAt: updated },
    { merge: true }
  );
  mergeBatch.set(
    hypRef,
    { responseCount: 2, spectrumScore: 0.85, updatedAt: updated },
    { merge: true }
  );
  await assertSucceeds(mergeBatch.commit());

  // Batch 3: attempting to mutate createdAt via SetOptions.merge() must fail
  const badBatch = aliceDb.batch();
  badBatch.set(
    memRef,
    { createdAt: updated, updatedAt: updated },
    { merge: true }
  );
  await assertFails(badBatch.commit());
});

