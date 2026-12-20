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
