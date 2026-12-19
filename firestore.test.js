const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DB_ID = "ai-studio-android-84acb4e7-975f-4f17-94f4-2c673dc60f38";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function dbFor(ctx) {
  return ctx.firestore({ databaseId: DB_ID });
}

function nowSafe() {
  return new Date(Date.now() - 1000);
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

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test("Unauthenticated users cannot read or write community collections", async () => {
  const unauth = dbFor(testEnv.unauthenticatedContext());
  const ts = nowSafe();

  await assertFails(unauth.collection("app_ratings").doc("userA").get());
  await assertFails(unauth.collection("community_opinions").get());
  await assertFails(unauth.collection("feature_suggestions").get());
  await assertFails(unauth.collection("bug_reports").get());
  await assertFails(
    unauth.collection("app_ratings").doc("userA").set({
      authorUid: "userA",
      authorDisplayName: "أحمد",
      stars: 5,
      section: "عام",
      comment: "رائع",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Users can create & update their own rating but not impersonate others, exceed 1-5 stars, or spoof future time", async () => {
  const alice = dbFor(testEnv.authenticatedContext("alice"));
  const bob = dbFor(testEnv.authenticatedContext("bob"));
  const ts = nowSafe();

  await assertSucceeds(
    alice.collection("app_ratings").doc("alice").set({
      authorUid: "alice",
      authorDisplayName: "أحمد م.",
      stars: 5,
      section: "عام",
      comment: "ممتاز",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("app_ratings").doc("alice").update({
      stars: 4,
      comment: "ممتاز جداً",
      updatedAt: nowSafe(),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    alice.collection("app_ratings").doc("alice").update({
      createdAt: nowSafe(),
      updatedAt: nowSafe(),
    })
  );

  // Bob cannot overwrite Alice's rating
  await assertFails(
    bob.collection("app_ratings").doc("alice").update({
      stars: 1,
      comment: "تخريب",
      updatedAt: nowSafe(),
    })
  );

  // Out-of-range stars rejected
  await assertFails(
    bob.collection("app_ratings").doc("bob").set({
      authorUid: "bob",
      authorDisplayName: "سارة",
      stars: 6,
      section: "عام",
      comment: "test",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  const futureTs = new Date(Date.now() + 3600_000);
  await assertFails(
    bob.collection("app_ratings").doc("bob").set({
      authorUid: "bob",
      authorDisplayName: "سارة",
      stars: 4,
      section: "عام",
      comment: "test",
      createdAt: futureTs,
      updatedAt: futureTs,
    })
  );
});

test("Opinions support likes (+/-1), comments, reject ghost fields and non-owner deletes", async () => {
  const alice = dbFor(testEnv.authenticatedContext("alice"));
  const bob = dbFor(testEnv.authenticatedContext("bob"));
  const ts = nowSafe();

  const opRef = await assertSucceeds(
    alice.collection("community_opinions").add({
      authorUid: "alice",
      authorDisplayName: "أحمد",
      likedText: "التصميم رائع",
      dislikedText: "",
      improvementText: "مزيد من الاختبارات",
      section: "الرئيسية",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ghost field (email leak attempt) rejected
  await assertFails(
    alice.collection("community_opinions").add({
      authorUid: "alice",
      authorDisplayName: "أحمد",
      likedText: "ok",
      dislikedText: "",
      improvementText: "",
      section: "عام",
      likesCount: 0,
      commentsCount: 0,
      email: "leak@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can like (+1) and add a comment
  await assertSucceeds(
    bob.collection("community_opinions").doc(opRef.id).collection("likes").doc("bob").set({
      userUid: "bob",
      createdAt: nowSafe(),
    })
  );
  await assertSucceeds(
    bob.collection("community_opinions").doc(opRef.id).update({ likesCount: 1 })
  );
  // Jump by +5 rejected
  await assertFails(
    bob.collection("community_opinions").doc(opRef.id).update({ likesCount: 6 })
  );

  await assertSucceeds(
    bob.collection("community_opinions").doc(opRef.id).collection("comments").add({
      authorUid: "bob",
      authorDisplayName: "سارة",
      text: "أتفق معك!",
      createdAt: nowSafe(),
    })
  );
  await assertSucceeds(
    bob.collection("community_opinions").doc(opRef.id).update({ commentsCount: 1 })
  );

  // Bob cannot delete Alice's opinion
  await assertFails(bob.collection("community_opinions").doc(opRef.id).delete());
});

test("Suggestions allow voting +/-1, prevent user status escalation, allow verified admin status & notifications", async () => {
  const alice = dbFor(testEnv.authenticatedContext("alice"));
  const bob = dbFor(testEnv.authenticatedContext("bob"));
  const admin = dbFor(
    testEnv.authenticatedContext("adminUser", {
      email: "matyws380@gmail.com",
      email_verified: true,
    })
  );
  const ts = nowSafe();

  const s1 = await assertSucceeds(
    alice.collection("feature_suggestions").add({
      authorUid: "alice",
      authorDisplayName: "أحمد",
      title: "وضع القراءة الليلي",
      description: "خلفية مريحة للعين داخل PDF",
      section: "المكتبة وPDF",
      votesCount: 0,
      status: "NEW",
      adminReply: "",
      mergedIntoId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob votes once (+1)
  await assertSucceeds(
    bob.collection("feature_suggestions").doc(s1.id).collection("votes").doc("bob").set({
      userUid: "bob",
      createdAt: nowSafe(),
    })
  );
  await assertSucceeds(
    bob.collection("feature_suggestions").doc(s1.id).update({ votesCount: 1 })
  );

  // Normal user cannot change status or self-assign admin
  await assertFails(
    bob.collection("feature_suggestions").doc(s1.id).update({
      status: "DONE",
      updatedAt: nowSafe(),
    })
  );
  await assertFails(
    bob.collection("admins").doc("bob").set({
      label: "fake",
      createdAt: nowSafe(),
    })
  );

  // Verified admin can update status, reply, and notify reporter
  await assertSucceeds(
    admin.collection("feature_suggestions").doc(s1.id).update({
      status: "PLANNED",
      adminReply: "قريباً في التحديث القادم!",
      updatedAt: nowSafe(),
    })
  );
  await assertSucceeds(
    admin.collection("user_notifications").doc("alice").collection("items").add({
      title: "تحديث حالة اقتراحك",
      message: "أصبحت الحالة: مخطط للتنفيذ",
      status: "PLANNED",
      read: false,
      createdAt: nowSafe(),
    })
  );
});

test("Bug reports are private to reporter and verified admins", async () => {
  const alice = dbFor(testEnv.authenticatedContext("alice"));
  const bob = dbFor(testEnv.authenticatedContext("bob"));
  const admin = dbFor(
    testEnv.authenticatedContext("adminUser", {
      email: "matyws380@gmail.com",
      email_verified: true,
    })
  );
  const ts = nowSafe();

  const bugRef = await assertSucceeds(
    alice.collection("bug_reports").add({
      authorUid: "alice",
      referenceCode: "DR-123456",
      category: "المساعد الذكي",
      description: "حدث بطء أثناء الرد",
      appVersion: "5.0",
      deviceModel: "Pixel 8",
      androidVersion: "Android 15",
      attachmentNote: "",
      status: "NEW",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can query own reports (matching Kotlin repository filter)
  await assertSucceeds(
    alice
      .collection("bug_reports")
      .where("authorUid", "==", "alice")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Bob cannot read Alice's report or list all reports
  await assertFails(bob.collection("bug_reports").doc(bugRef.id).get());
  await assertFails(bob.collection("bug_reports").get());

  // Verified admin can read & update
  await assertSucceeds(admin.collection("bug_reports").doc(bugRef.id).get());
  await assertSucceeds(
    admin.collection("bug_reports").doc(bugRef.id).update({
      status: "REVIEWING",
      adminReply: "جارٍ الفحص",
      updatedAt: nowSafe(),
    })
  );
});

test("Content reports and non-verified matching email admin rejection", async () => {
  const alice = dbFor(testEnv.authenticatedContext("alice"));
  const fakeAdmin = dbFor(
    testEnv.authenticatedContext("impostor", {
      email: "matyws380@gmail.com",
      email_verified: false,
    })
  );
  const admin = dbFor(
    testEnv.authenticatedContext("adminUser", {
      email: "matyws380@gmail.com",
      email_verified: true,
    })
  );

  await assertSucceeds(
    alice.collection("content_reports").add({
      reporterUid: "alice",
      targetType: "OPINION",
      targetId: "op1",
      parentId: "",
      reason: "محتوى غير مناسب",
      createdAt: nowSafe(),
    })
  );

  // Normal user & unverified email impostor cannot read moderation queue
  await assertFails(alice.collection("content_reports").get());
  await assertFails(fakeAdmin.collection("content_reports").get());

  // Verified admin can read moderation queue
  await assertSucceeds(admin.collection("content_reports").get());
});
