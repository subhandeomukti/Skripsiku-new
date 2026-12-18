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

function validDocPayload(uid, created) {
  return {
    userId: uid,
    docType: "MAKALAH",
    title: "Implementasi Machine Learning untuk Deteksi Hoaks Akademik",
    subtitle: "Studi Kasus Mahasiswa Indonesia",
    courseName: "Kecerdasan Buatan",
    authorName: "Siti Aminah",
    nim: "202401001",
    lecturerName: "Dr. Budi Santoso",
    studyProgram: "Informatika",
    faculty: "Fakultas Teknik",
    campusName: "Universitas Indonesia",
    year: "2026",
    campusTemplate: "STANDAR_MAKALAH",
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    logoPosition: "ABOVE_TITLE",
    logoSizeCm: 3.0,
    journalColumns: 1,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    wordCount: 0,
    targetWords: 3500,
    sectionCount: 1,
    completedSections: 0,
    status: "DRAFT",
    customTemplateAttached: false,
    createdAt: created,
    updatedAt: created,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles or documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("documents").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set(validDocPayload(ALICE_UID, now))
  );
});

test("Owner can create and partially update profile, documents, sections, references, and diagrams", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Siti Aminah",
      email: "siti@campus.ac.id",
      dailyWordGoal: 500,
      totalWordsWritten: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set(validDocPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").update({
      wordCount: 450,
      completedSections: 1,
      status: "REVIEW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").collection("sections").doc("sec_1").set({
      userId: ALICE_UID,
      docId: "doc_1",
      orderIndex: 0,
      chapterGroup: "BAB I PENDAHULUAN",
      sectionTitle: "1.1 Latar Belakang",
      content: "Paragraf pembuka yang baku sesuai EYD V.",
      wordCount: 7,
      completed: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").collection("references").doc("ref_1").set({
      userId: ALICE_UID,
      docId: "doc_1",
      title: "Indonesian NLP Survey",
      authors: "Santoso, B.",
      year: "2024",
      journalName: "Jurnal Ilmu Komputer",
      publisherCity: "Depok",
      volume: "12",
      issue: "2",
      pages: "10-22",
      doi: "10.1234/jik.2024.12",
      doiVerified: true,
      sourceDb: "Crossref",
      directQuote: "Pemrosesan bahasa Indonesia memerlukan korpus baku.",
      quotePageNote: "hlm. 14",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").collection("diagrams").doc("diag_1").set({
      userId: ALICE_UID,
      docId: "doc_1",
      title: "Kerangka Pemikiran",
      diagramType: "KERANGKA_PEMIKIRAN",
      svgContent: "<svg xmlns='http://www.w3.org/2000/svg'></svg>",
      nodesCount: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Rejects cross-user reads/writes, @DocumentId id key, ghost fields, and immutable timestamp mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set(validDocPayload(ALICE_UID, created))
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").delete());

  // Ghost field & extra @DocumentId 'id' rejected
  const payloadWithId = validDocPayload(ALICE_UID, created);
  payloadWithId.id = "doc_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_2").set(payloadWithId)
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_3").set(
      validDocPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
});
