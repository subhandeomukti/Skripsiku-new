import { createRequire } from "node:module";
import { test, before, after, beforeEach } from "node:test";
import fs from "node:fs";

const require = createRequire(import.meta.url);
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_1";
const OWNER_EMAIL = "subhandeomukti@gmail.com";
const SECOND_ADMIN_UID = "admin_uid_2";
const SECOND_ADMIN_EMAIL = "teman.admin@gmail.com";
const USER_UID = "student_uid_3";
const USER_EMAIL = "mahasiswa@gmail.com";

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

test("app_admins: unauthenticated user cannot read, list, or write", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).get());
  await assertFails(unauthDb.collection("app_admins").get());
  await assertFails(
    unauthDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).set({
      email: SECOND_ADMIN_EMAIL,
      addedByUid: USER_UID,
      addedByEmail: USER_EMAIL,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("app_admins: primary owner can add, list, and delete extra admin Gmail; added admin gains immediate access", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const secondAdminDb = testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const regularUserDb = testEnv.authenticatedContext(USER_UID, {
    email: USER_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);

  // Regular user cannot add admin or list admins
  await assertFails(
    regularUserDb.collection("app_admins").doc(USER_EMAIL).set({
      email: USER_EMAIL,
      addedByUid: USER_UID,
      addedByEmail: USER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(regularUserDb.collection("app_admins").get());

  // Regular user CAN check their own admin doc via get (without leaking list)
  await assertSucceeds(regularUserDb.collection("app_admins").doc(USER_EMAIL).get());
  await assertFails(regularUserDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).get());

  // Owner adds second admin
  await assertSucceeds(
    ownerDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).set({
      email: SECOND_ADMIN_EMAIL,
      addedByUid: OWNER_UID,
      addedByEmail: OWNER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can list all admins
  await assertSucceeds(ownerDb.collection("app_admins").get());

  // Second admin can now read own status, list admins, and add another admin
  await assertSucceeds(secondAdminDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).get());
  await assertSucceeds(secondAdminDb.collection("app_admins").get());
  await assertSucceeds(
    secondAdminDb.collection("app_admins").doc("dosen@gmail.com").set({
      email: "dosen@gmail.com",
      addedByUid: SECOND_ADMIN_UID,
      addedByEmail: SECOND_ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot delete primary owner
  await assertFails(secondAdminDb.collection("app_admins").doc(OWNER_EMAIL).delete());

  // Owner can remove extra admin
  await assertSucceeds(ownerDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).delete());
});

test("app_admins: rejects tampered future timestamp or invalid email", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const future = new Date(Date.now() + 120000);
  await assertFails(
    ownerDb.collection("app_admins").doc("bad-email").set({
      email: "bad-email",
      addedByUid: OWNER_UID,
      addedByEmail: OWNER_EMAIL,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    ownerDb.collection("app_admins").doc(SECOND_ADMIN_EMAIL).set({
      email: SECOND_ADMIN_EMAIL,
      addedByUid: OWNER_UID,
      addedByEmail: OWNER_EMAIL,
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("users & documents: owner isolation and profile creation succeed while cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(USER_UID, {
    email: USER_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).set({
      userId: USER_UID,
      displayName: "Mahasiswa Uji",
      email: USER_EMAIL,
      university: "",
      studyProgram: "",
      nim: "",
      dailyWordGoal: 500,
      totalWordsWritten: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(USER_UID).get());
  await assertSucceeds(aliceDb.collection("users").doc(USER_UID).collection("documents").get());
});

test("documents, sections & references: createDocumentWithSections (with includeKataPengantar), update, and addReference succeed; ghost/cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(USER_UID, {
    email: USER_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 3000);
  const docId = "makalah_iaz_01";
  const docRef = aliceDb.collection("users").doc(USER_UID).collection("documents").doc(docId);

  // Batch create document + initial sections (mirrors SkripsiRepository.createDocumentWithSections)
  const batch = aliceDb.batch();
  batch.set(docRef, {
    userId: USER_UID,
    docType: "MAKALAH",
    title: "Peran Ekonomi Syariah dalam Pemberdayaan UMKM Lokal",
    subtitle: "",
    courseName: "Ekonomi Syariah",
    authorName: "Mahasiswa Uji",
    nim: "20230101045",
    lecturerName: "Dosen Pengampu",
    studyProgram: "Ekonomi Syariah",
    faculty: "",
    campusName: "Institut KH. Abuzairi, Bondowoso",
    year: "2026",
    campusTemplate: "IAZ_MAKALAH_WAJIB",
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
    targetWords: 2500,
    sectionCount: 2,
    completedSections: 0,
    status: "DRAFT",
    customTemplateAttached: false,
    customTemplateName: "",
    logoLocalPath: "",
    includeKataPengantar: false,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(docRef.collection("sections").doc("sec_0"), {
    userId: USER_UID,
    docId,
    orderIndex: 0,
    chapterGroup: "BAB I PENDAHULUAN",
    sectionTitle: "1.1 Latar Belakang",
    content: "",
    wordCount: 0,
    completed: false,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(docRef.collection("sections").doc("sec_1"), {
    userId: USER_UID,
    docId,
    orderIndex: 1,
    chapterGroup: "BAB I PENDAHULUAN",
    sectionTitle: "1.2 Rumusan Masalah",
    content: "",
    wordCount: 0,
    completed: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Add verified reference (mirrors SkripsiRepository.addReference)
  await assertSucceeds(
    docRef.collection("references").doc("ref_1").set({
      userId: USER_UID,
      docId,
      title: "Literasi Keuangan Syariah untuk Usaha Mikro",
      authors: "Zainuddin, Ahmad",
      year: "2023",
      journalName: "Jurnal Ekonomi Islam Nusantara",
      publisherCity: "",
      volume: "8",
      issue: "2",
      pages: "101-118",
      doi: "10.1234/jein.2023.82",
      doiVerified: true,
      sourceDb: "Crossref",
      directQuote: "Abstrak penelitian...",
      quotePageNote: "Halaman belum tersedia pada metadata sumber",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Update metadata including includeKataPengantar (mirrors updateDocumentMetadata)
  await assertSucceeds(
    docRef.update({
      includeKataPengantar: true,
      status: "REVIEW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Replace sections batch: update sec_1 & create sec_2 (mirrors replaceDocumentSections)
  const replaceBatch = aliceDb.batch();
  replaceBatch.update(docRef.collection("sections").doc("sec_1"), {
    orderIndex: 1,
    chapterGroup: "BAB I PENDAHULUAN",
    sectionTitle: "1.2 Rumusan Masalah",
    content: "1. Bagaimana peran prinsip ekonomi syariah?",
    wordCount: 6,
    completed: true,
    updatedAt: new Date(Date.now() - 1000),
  });
  replaceBatch.set(docRef.collection("sections").doc("sec_2"), {
    userId: USER_UID,
    docId,
    orderIndex: 2,
    chapterGroup: "BAB II PEMBAHASAN",
    sectionTitle: "2.1 Peran Prinsip Ekonomi Syariah",
    content: "",
    wordCount: 0,
    completed: false,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(replaceBatch.commit());

  // Cross-user access & ghost key injection must be rejected
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("documents").doc(docId).get());
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).collection("documents").doc("bad_doc").set({
      userId: USER_UID,
      docType: "MAKALAH",
      title: "Ghost",
      ghostField: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("library_templates: students can only read published templates and cannot publish", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  const tplPayload = {
    name: "Template Makalah Kampus Test",
    category: "MAKALAH",
    description: "Template makalah resmi kampus.",
    creatorOrSource: "Mahasiswa",
    institution: "Institut Test",
    updatedLabel: "Desember 2026",
    popularityScore: 10,
    docType: "MAKALAH",
    campusTemplate: "SN-Dikti",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "BAB I-III",
    rulesSummary: "Standar kampus",
    previewLines: "COVER\nBAB I",
    fileUrl: "",
    storagePath: "",
    isBuiltin: false,
    isPublished: true,
    submittedByUid: USER_UID,
    submittedByEmail: USER_EMAIL,
    createdAt: ts,
    updatedAt: ts,
  };

  // Student and unauth cannot publish
  await assertFails(studentDb.collection("library_templates").doc("tpl_1").set(tplPayload));
  await assertFails(unauthDb.collection("library_templates").doc("tpl_1").set(tplPayload));

  // Admin can publish
  await assertSucceeds(ownerDb.collection("library_templates").doc("tpl_1").set(tplPayload));

  // Student can read published template, cannot delete
  await assertSucceeds(studentDb.collection("library_templates").doc("tpl_1").get());
  await assertFails(studentDb.collection("library_templates").doc("tpl_1").delete());

  // Unpublished draft visible only to admin
  await assertSucceeds(
    ownerDb.collection("library_templates").doc("tpl_draft").set({ ...tplPayload, isPublished: false })
  );
  await assertFails(studentDb.collection("library_templates").doc("tpl_draft").get());
  await assertSucceeds(ownerDb.collection("library_templates").doc("tpl_draft").get());
});

test("template_reports: student submits as MENUNGGU, cannot self-approve, admin moderates, owner revises PERLU_REVISI", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext("bob_uid_9", { email: "bob@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 2000);

  const reportPayload = {
    submissionType: "USULAN_TEMPLATE",
    targetTemplateId: "",
    targetTemplateName: "",
    templateName: "Makalah Fakultas Tarbiyah",
    institution: "Institut KH. Abu Zairi",
    category: "MAKALAH",
    description: "Template makalah wajib fakultas.",
    reasonOrDetail: "Belum tersedia di perpustakaan.",
    problemType: "FORMAT_TIDAK_SESUAI",
    attachmentName: "template.docx",
    attachmentUrl: "",
    attachmentStoragePath: "",
    attachmentMime: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    screenshotName: "",
    screenshotUrl: "",
    screenshotStoragePath: "",
    status: "MENUNGGU",
    adminNote: "",
    aiHint: "",
    publishedTemplateId: "",
    submittedByUid: USER_UID,
    submittedByEmail: USER_EMAIL,
    submittedByName: "Alice",
    createdAt: ts,
    updatedAt: ts,
  };

  // Cannot self-approve on create
  await assertFails(
    studentDb.collection("template_reports").doc("rep_bad").set({ ...reportPayload, status: "DISETUJUI" })
  );

  // Valid create by student
  await assertSucceeds(studentDb.collection("template_reports").doc("rep_1").set(reportPayload));

  // Cross-user cannot read
  await assertFails(otherDb.collection("template_reports").doc("rep_1").get());

  // Student can read own, admin can read all
  await assertSucceeds(studentDb.collection("template_reports").doc("rep_1").get());
  await assertSucceeds(ownerDb.collection("template_reports").doc("rep_1").get());

  // Student cannot change status to DISETUJUI
  await assertFails(
    studentDb.collection("template_reports").doc("rep_1").update({
      status: "DISETUJUI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin requests revision
  await assertSucceeds(
    ownerDb.collection("template_reports").doc("rep_1").update({
      status: "PERLU_REVISI",
      adminNote: "Mohon lengkapi deskripsi margin.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student resubmits PERLU_REVISI -> MENUNGGU without altering adminNote
  await assertSucceeds(
    studentDb.collection("template_reports").doc("rep_1").update({
      description: "Margin 4-3-3-3 cm, TNR 12pt, spasi 1.5.",
      status: "MENUNGGU",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("ai_chats: strictly isolated per authenticated owner", async () => {
  const aliceDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext("bob_uid_9", { email: "bob@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 2000);

  const chatRef = aliceDb.collection("users").doc(USER_UID).collection("ai_chats").doc("chat_1");
  await assertSucceeds(
    chatRef.set({
      userId: USER_UID,
      title: "Diskusi Skripsi Ekonomi Syariah",
      lastMessagePreview: "Halo AI...",
      messageCount: 1,
      pinnedContextLabel: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const msgRef = chatRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: USER_UID,
      conversationId: "chat_1",
      role: "user",
      text: "Jelaskan rumusan masalah yang baik.",
      attachmentSummary: "",
      sourcesJson: "",
      orderIndex: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or write Alice's chat or messages
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("ai_chats").doc("chat_1").get());
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("ai_chats").doc("chat_1").collection("messages").doc("msg_1").get());
  await assertFails(
    bobDb.collection("users").doc(USER_UID).collection("ai_chats").doc("chat_1").collection("messages").doc("msg_2").set({
      userId: "bob_uid_9",
      conversationId: "chat_1",
      role: "user",
      text: "Injected",
      attachmentSummary: "",
      sourcesJson: "",
      orderIndex: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("user_activity_logs: owner logs Gmail & duration, cannot spoof/decrease or list others, admin can list all", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(SECOND_ADMIN_UID, { email: SECOND_ADMIN_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 5000);

  const validLog = {
    userId: USER_UID,
    email: USER_EMAIL,
    displayName: "Mahasiswa Uji",
    deviceModel: "Xiaomi Redmi Note 13 (Android 14)",
    appVersion: "1.0.12 (12)",
    loginCount: 1,
    totalUsageSeconds: 0,
    lastSessionSeconds: 0,
    firstLoginAt: ts,
    lastLoginAt: ts,
    lastActiveAt: ts,
    updatedAt: ts,
  };

  // Unauth rejected
  await assertFails(unauthDb.collection("user_activity_logs").doc(USER_UID).set(validLog));
  await assertFails(unauthDb.collection("user_activity_logs").get());

  // Spoofing another user's email rejected
  await assertFails(
    studentDb.collection("user_activity_logs").doc(USER_UID).set({
      ...validLog,
      email: "palsu@gmail.com",
    })
  );

  // Valid create by owner
  await assertSucceeds(studentDb.collection("user_activity_logs").doc(USER_UID).set(validLog));

  // Owner updates duration, login count & AI quota used words
  const later = new Date(Date.now() - 1000);
  await assertSucceeds(
    studentDb.collection("user_activity_logs").doc(USER_UID).update({
      loginCount: 2,
      totalUsageSeconds: 185,
      lastSessionSeconds: 185,
      aiQuotaUsedWords: 14500,
      lastLoginAt: later,
      lastActiveAt: later,
      updatedAt: later,
    })
  );

  // Owner CANNOT self-reset by bumping aiQuotaResetCount or spoofing aiQuotaResetByEmail
  await assertFails(
    studentDb.collection("user_activity_logs").doc(USER_UID).update({
      aiQuotaUsedWords: 0,
      aiQuotaResetCount: 1,
      aiQuotaResetByEmail: OWNER_EMAIL,
      updatedAt: later,
    })
  );

  // Non-admin user CANNOT reset another user's quota
  await assertFails(
    otherDb.collection("user_activity_logs").doc(USER_UID).update({
      aiQuotaUsedWords: 0,
      aiQuotaResetCount: 1,
      aiQuotaResetByEmail: SECOND_ADMIN_EMAIL,
      updatedAt: later,
    })
  );

  // Admin CAN reset another user's AI quota to 0
  await assertSucceeds(
    ownerDb.collection("user_activity_logs").doc(USER_UID).update({
      aiQuotaUsedWords: 0,
      aiQuotaResetCount: 1,
      aiQuotaResetByEmail: OWNER_EMAIL,
      updatedAt: later,
    })
  );

  // Cannot decrease totalUsageSeconds or tamper firstLoginAt
  await assertFails(
    studentDb.collection("user_activity_logs").doc(USER_UID).update({
      totalUsageSeconds: 10,
      updatedAt: later,
    })
  );
  await assertFails(
    studentDb.collection("user_activity_logs").doc(USER_UID).update({
      firstLoginAt: later,
      updatedAt: later,
    })
  );

  // Non-admin user cannot read another user's log or list collection
  await assertFails(otherDb.collection("user_activity_logs").doc(USER_UID).get());
  await assertFails(studentDb.collection("user_activity_logs").get());

  // Admin CAN list all Gmail activity logs and delete if needed
  await assertSucceeds(ownerDb.collection("user_activity_logs").get());
  await assertSucceeds(ownerDb.collection("user_activity_logs").doc(USER_UID).get());
});

test("app_config: admin can publish global update config; signed-in users can read update doc only", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 3000);

  const cfg = {
    updateUrl: "https://subhandeomukti.github.io/Skripsiku-new/version.json",
    latestVersionCode: 15,
    latestVersionName: "1.0.15",
    apkUrl: "https://subhandeomukti.github.io/Skripsiku-new/downloads/SkripsiKu-v1.0.apk?v=15",
    releaseUrl: "https://github.com/subhandeomukti/Skripsiku-new/releases/download/v1.0.15/SkripsiKu-v1.0.apk",
    sha256: "abc123",
    sizeBytes: 12345678,
    releaseNotes: "Perbaikan update otomatis dan log admin.",
    publishedAt: "2026-12-21T12:00:00Z",
    updatedByUid: OWNER_UID,
    updatedByEmail: OWNER_EMAIL,
    createdAt: ts,
    updatedAt: ts,
  };

  // Student and unauth cannot write app_config
  await assertFails(studentDb.collection("app_config").doc("update").set(cfg));
  await assertFails(unauthDb.collection("app_config").doc("update").get());

  // Admin creates app_config/update
  await assertSucceeds(ownerDb.collection("app_config").doc("update").set(cfg));

  // Signed-in users CAN read app_config/update so auto-update works across all phones
  await assertSucceeds(studentDb.collection("app_config").doc("update").get());
  await assertFails(studentDb.collection("app_config").get());

  // Admin updates config
  await assertSucceeds(
    ownerDb.collection("app_config").doc("update").update({
      latestVersionCode: 16,
      latestVersionName: "1.0.16",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
