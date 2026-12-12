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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("resources").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("skillGoals").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("flashcards").get()
  );

  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Hacker",
        cefrLevel: "B1-B2",
        dailyGoalMinutes: 30,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can create and partially update UserProfile and SkillGoals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmed",
      cefrLevel: "B1-B2",
      dailyGoalMinutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 60,
      cefrLevel: "C1-C2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("skillGoals")
      .doc("reading")
      .set({
        skillType: "READING",
        weeklyTargetMinutes: 120,
        loggedMinutes: 0,
        completedResourcesCount: 0,
        sessionsCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("skillGoals")
      .doc("reading")
      .update({
        loggedMinutes: 25,
        sessionsCount: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject mismatched skillId vs skillType
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("skillGoals")
      .doc("listening")
      .set({
        skillType: "READING",
        weeklyTargetMinutes: 120,
        loggedMinutes: 0,
        completedResourcesCount: 0,
        sessionsCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Owner can create, list, and update StudyResources, StudySessions, and Flashcards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_news_levels")
      .set({
        title: "News in Levels",
        url: "https://www.newsinlevels.com",
        skillType: "READING",
        researchMethod: "COMPREHENSIBLE_INPUT",
        cefrLevel: "B1-B2",
        status: "SAVED",
        notes: "Krashen i+1 daily reading",
        minutesSpent: 0,
        curatedFlag: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_news_levels")
      .update({
        status: "IN_PROGRESS",
        minutesSpent: 20,
        updatedAt: updated,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_1")
      .set({
        skillType: "READING",
        strandType: "MEANING_INPUT",
        durationMinutes: 20,
        resourceTitle: "News in Levels",
        takeaway: "Learned 3 collocations in context",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("flashcards")
      .doc("card_1")
      .set({
        frontEnglish: "break the ice",
        backArabic: "يكسر الجليد / يبدأ المحادثة بودّ",
        exampleSentence: "A light joke helps break the ice in meetings.",
        skillType: "SPEAKING",
        intervalDays: 1,
        repetitions: 0,
        easeFactor: 2.5,
        nextReviewEpochMs: Date.now(),
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("flashcards")
      .doc("card_1")
      .update({
        intervalDays: 3,
        repetitions: 1,
        easeFactor: 2.6,
        nextReviewEpochMs: Date.now() + 259200000,
        updatedAt: updated,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resources").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studySessions").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("flashcards").get()
  );
});

test("Rejects @DocumentId 'id' field, immutable mutations, future timestamps, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const future = new Date(Date.now() + 120000);

  // Reject extra 'id' field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_bad")
      .set({
        id: "res_bad",
        title: "Bad ID Field",
        url: "",
        skillType: "READING",
        researchMethod: "EXTENSIVE_READING",
        cefrLevel: "A1-A2",
        status: "SAVED",
        notes: "",
        minutesSpent: 0,
        curatedFlag: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_future")
      .set({
        skillType: "LISTENING",
        strandType: "MEANING_INPUT",
        durationMinutes: 15,
        resourceTitle: "Podcast",
        takeaway: "",
        createdAt: future,
        updatedAt: future,
      })
  );

  // Create valid resource, then test shadow update & immutable field mutation
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_valid")
      .set({
        title: "BBC 6 Minute English",
        url: "https://www.bbc.co.uk/learningenglish",
        skillType: "LISTENING",
        researchMethod: "NARROW_LISTENING",
        cefrLevel: "B1-B2",
        status: "SAVED",
        notes: "",
        minutesSpent: 0,
        curatedFlag: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject immutable createdAt update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_valid")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_valid")
      .update({
        isAdmin: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    const past = new Date(Date.now() - 10000);
    await bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      cefrLevel: "A1-A2",
      dailyGoalMinutes: 30,
      createdAt: past,
      updatedAt: past,
    });
    await bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("resources")
      .doc("bob_res")
      .set({
        title: "Bob Resource",
        url: "",
        skillType: "WRITING",
        researchMethod: "OUTPUT_HYPOTHESIS",
        cefrLevel: "B1-B2",
        status: "SAVED",
        notes: "",
        minutesSpent: 0,
        curatedFlag: false,
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("resources").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("resources")
      .doc("bob_res")
      .update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("resources")
      .doc("bob_res")
      .delete()
  );
});

test("Owner can add PDF book, Audiobook, and Comic resources and update page/unit progress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_pdf_book")
      .set({
        title: "Atomic Habits.pdf",
        url: "",
        skillType: "READING",
        researchMethod: "EXTENSIVE_READING",
        cefrLevel: "B1-B2",
        status: "IN_PROGRESS",
        notes: "Daily extensive reading",
        minutesSpent: 0,
        curatedFlag: false,
        mediaType: "PDF_BOOK",
        localUri: "content://com.android.providers.downloads.documents/document/42",
        currentUnit: 12,
        totalUnits: 240,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_pdf_book")
      .update({
        currentUnit: 25,
        totalUnits: 240,
        updatedAt: updated,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resources")
      .doc("res_invalid_media")
      .set({
        title: "Invalid",
        url: "",
        skillType: "READING",
        researchMethod: "EXTENSIVE_READING",
        cefrLevel: "B1-B2",
        status: "SAVED",
        notes: "",
        minutesSpent: 0,
        curatedFlag: false,
        mediaType: "EXE_FILE",
        localUri: "",
        currentUnit: 0,
        totalUnits: 0,
        createdAt: created,
        updatedAt: created,
      })
  );
});

