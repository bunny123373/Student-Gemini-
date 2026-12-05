const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_au_student";
const BOB_UID = "bob_au_student";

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

function validUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Ravi Kumar",
    email: "ravi@andhrauniversity.edu.in",
    selectedUniversity: "Andhra University (AU)",
    selectedCourseId: "bsc_mpcs",
    selectedRegulation: "2024",
    selectedSemester: 3,
    dailyGoalMinutes: 60,
    completedMinutesToday: 20,
    streakDays: 4,
    completedTopicIds: ["au_r24_s3_ds_u1"],
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("bookmarks").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("notes").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("courses").where("visibility", "==", "PUBLIC").get());
});

test("UserProfile: owner create, partial updates, and strict cross-user & ghost-field isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  // Owner read succeeds; Bob cannot read Alice's PII profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Valid Action 1: Update academic selection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedUniversity: "Acharya Nagarjuna University (ANU)",
      selectedRegulation: "2025",
      selectedSemester: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid Action 2: Update study progress & daily goal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 90,
      completedMinutesToday: 45,
      streakDays: 5,
      completedTopicIds: ["au_r24_s3_ds_u1", "au_r24_s3_ds_u2"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject invalid regulation year
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedRegulation: "2019",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 45,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Recent views and immutable mock attempts under users/{uid}", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recent_views").doc("view_1").set({
      itemType: "NOTE",
      itemId: "note_ds_u1",
      title: "Unit 1: Linked Lists & Stacks",
      subtitle: "B.Sc MPCs • Sem 3 • R24",
      subjectId: "bsc_s3_ds",
      regulation: "2024",
      viewedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recent_views").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recent_views").get()
  );

  // Mock attempt create succeeds, update is strictly forbidden (immutable)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mock_attempts").doc("att_1").set({
      mockTestId: "mock_bsc_s3_ds_1",
      testTitle: "Data Structures Unit 1-3 Timed Mock",
      subjectId: "bsc_s3_ds",
      subjectName: "Data Structures using C",
      regulation: "2024",
      semester: 3,
      score: 8,
      totalQuestions: 10,
      durationSeconds: 420,
      completedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mock_attempts").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mock_attempts").doc("att_1").update({
      score: 10,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mock_attempts").get()
  );
});

test("Bookmarks: scoped queries, owner CRUD, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("bookmarks").doc("bm_1").set({
      userId: ALICE_UID,
      itemType: "PAPER",
      itemId: "paper_bcom_s1_fa_2024",
      title: "Financial Accounting Nov 2024 Paper",
      subtitle: "B.Com General • Sem 1 • R24",
      subjectId: "bcom_s1_fa",
      regulation: "2024",
      createdAt: now,
    })
  );

  // Scoped query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("bookmarks").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("bookmarks").get());

  // Cross-user read/delete fails
  await assertFails(bobDb.collection("bookmarks").doc("bm_1").get());
  await assertFails(bobDb.collection("bookmarks").doc("bm_1").delete());

  // Spoofed userId create fails
  await assertFails(
    bobDb.collection("bookmarks").doc("bm_spoof").set({
      userId: ALICE_UID,
      itemType: "NOTE",
      itemId: "x",
      title: "Spoof",
      subtitle: "",
      subjectId: "sub_1",
      regulation: "2024",
      createdAt: now,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("bookmarks").doc("bm_1").delete());
});

test("Notes: bilingual AI/custom student notes enforce ownership, schema & partial update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("notes").doc("note_ai_1").set({
      userId: ALICE_UID,
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      university: "Andhra University (AU)",
      regulation: "2024",
      semester: 1,
      title: "Double Entry System Explained",
      englishExplanation: "Every transaction affects two accounts equally: debit and credit.",
      teluguExplanation: "ప్రతి వ్యాపార లావాదేవీ రెండు ఖాతాలను సమానంగా ప్రభావితం చేస్తుంది.",
      shortAnswer: "Double entry records dual aspects of each transaction.",
      longAnswer: "Detailed 10-mark exam answer with golden rules of accounting.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("notes").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("notes").get());
  await assertFails(bobDb.collection("notes").doc("note_ai_1").get());

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("notes").doc("note_ai_1").update({
      title: "Double Entry System (Revised)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Extra @DocumentId 'id' key rejected on create
  await assertFails(
    aliceDb.collection("notes").doc("note_bad_id").set({
      id: "note_bad_id",
      userId: ALICE_UID,
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      university: "Andhra University (AU)",
      regulation: "2024",
      semester: 1,
      title: "Bad Note",
      englishExplanation: "Test",
      teluguExplanation: "",
      shortAnswer: "",
      longAnswer: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Catalog collections enforce PUBLIC query filter and forbid client writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("courses").doc("bcom_gen").set({
      visibility: "PUBLIC",
      title: "B.Com General",
    });
    await adminDb.collection("subjects").doc("bcom_s1_fa").set({
      visibility: "PUBLIC",
      title: "Financial Accounting",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Filtered PUBLIC query succeeds
  await assertSucceeds(
    aliceDb.collection("courses").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    aliceDb.collection("subjects").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered list fails
  await assertFails(aliceDb.collection("courses").get());

  // Client writes to catalog collections fail
  await assertFails(
    aliceDb.collection("courses").doc("hacked").set({
      visibility: "PUBLIC",
      title: "Fake Course",
    })
  );
  await assertFails(
    aliceDb.collection("question_papers").doc("p1").set({
      visibility: "PUBLIC",
      title: "Fake Paper",
    })
  );
});

test("UserProfile Action 3: Exam Countdown & LMR Star Qs Mastery updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nextExamTitle: "AU Sem 3 Regular Exams",
      nextExamDateMillis: Date.now() + 86400000 * 14,
      masteredQuestionIds: ["star_q_1", "star_q_2"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative date millis
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nextExamDateMillis: -100,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Solved papers & Star Qs subcollections enforce strict owner isolation & schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("solved_papers").doc("paper_1").set({
      paperId: "paper_bcom_s1_fa_2024",
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      courseName: "B.Com General",
      university: "Andhra University (AU)",
      regulation: "2024",
      semester: 1,
      examYear: 2024,
      sessionLabel: "Nov/Dec",
      solutionsJson: '[{"section":"A","question":"Define Accounting","answerEnglish":"Systematic recording"}]',
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("solved_papers").doc("paper_1").update({
      solutionsJson: '[{"section":"A","question":"Define Accounting","answerEnglish":"Updated solution"}]',
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("solved_papers").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("star_questions").doc("star_1").set({
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      university: "Andhra University (AU)",
      regulation: "2024",
      semester: 1,
      unitNumber: 1,
      starRating: 5,
      marks: 10,
      question: "Explain Golden Rules of Accounting with journal examples.",
      answerEnglish: "Personal, Real, and Nominal account rules.",
      answerTelugu: "వ్యక్తిగత, వాస్తవ, నామమాత్రపు ఖాతాల నియమాలు.",
      examTip: "Always draw a neat 5-column journal table.",
      createdAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("star_questions").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("star_questions").doc("star_bad").set({
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      university: "Andhra University (AU)",
      regulation: "2024",
      semester: 1,
      unitNumber: 1,
      starRating: 7,
      marks: 10,
      question: "Invalid star rating test",
      answerEnglish: "Test",
      answerTelugu: "",
      examTip: "",
      createdAt: now,
    })
  );
});

test("Community notes allow PUBLIC regulation-scoped peer reads and strict author-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("community_notes").doc("cn_1").set({
      visibility: "PUBLIC",
      authorId: ALICE_UID,
      authorName: "Alice AU",
      university: "Andhra University (AU)",
      courseId: "bcom_gen",
      subjectId: "bcom_s1_fa",
      subjectName: "Financial Accounting",
      regulation: "2024",
      semester: 1,
      unitNumber: 2,
      title: "Bank Reconciliation Statement Short Tricks",
      englishContent: "Start with Cash Book balance and adjust unpresented cheques clearly.",
      teluguContent: "క్యాష్ బుక్ బ్యాలెన్స్ తో ప్రారంభించి పాస్ బుక్ తేడాలను సరిచేయండి.",
      examTip: "Highlight Plus and Minus columns cleanly.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Authenticated peer Bob can read PUBLIC community notes; unauthenticated cannot
  await assertSucceeds(
    bobDb.collection("community_notes").where("visibility", "==", "PUBLIC").where("regulation", "==", "2024").get()
  );
  await assertFails(bobDb.collection("community_notes").get());
  await assertFails(
    unauthDb.collection("community_notes").where("visibility", "==", "PUBLIC").get()
  );

  // Bob cannot edit or delete Alice's community note
  await assertFails(
    bobDb.collection("community_notes").doc("cn_1").update({
      title: "Hijacked Title",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("community_notes").doc("cn_1").delete());

  // Alice can update and delete her own note
  await assertSucceeds(
    aliceDb.collection("community_notes").doc("cn_1").update({
      title: "BRS Short Tricks (Updated)",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("community_notes").doc("cn_1").delete());
});

