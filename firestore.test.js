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
const ADMIN_UID = "admin_001";
const ANON_UID = "anon_guest_789";
const ADMIN_EMAIL = "jeregut222k@gmail.com";
const GOOGLE_TOKEN = { firebase: { sign_in_provider: "google.com" } };
const ANON_TOKEN = { firebase: { sign_in_provider: "anonymous" } };

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPostPayload(authorId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId,
    authorName: "Alice",
    appName: "SmartTube",
    downloaderCode: "28544",
    category: "STREAMING",
    appVersion: "v23.5",
    deviceTarget: "TV",
    notes: "Sin anuncios, ideal para Android TV",
    heartsCount: 0,
    copiesCount: 0,
    reportsCount: 0,
    verified: false,
    pinned: false,
    visibility: "public",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRemoteConfigPayload(overrides = {}) {
  return {
    maintenanceEnabled: false,
    maintenanceMessage: "Mantenimiento en curso.",
    minVersionCode: 1,
    forceUpdateMessage: "Actualiza a la nueva versión.",
    updateDownloaderCode: "730116",
    updateUrl: "https://example.com/update",
    bannerEnabled: true,
    bannerMessage: "Bienvenidos a Downloader Comunitario",
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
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

test("Unauthenticated user: cannot access code_posts, app_config, banned_users, or user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("code_posts").where("visibility", "==", "public").get()
  );
  await assertFails(unauthDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("banned_users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});

test("Authenticated user: create with category, filtered query, author edit, copy increment, and bookmark succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, GOOGLE_TOKEN).firestore();
  const postRef = aliceDb.collection("code_posts").doc("post_1");

  await assertSucceeds(postRef.set(validPostPayload(ALICE_UID)));

  // Public filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("code_posts").where("visibility", "==", "public").get()
  );
  await assertFails(aliceDb.collection("code_posts").get());

  // Author can edit appName, downloaderCode, category, appVersion, deviceTarget, notes
  await assertSucceeds(
    postRef.update({
      appName: "SmartTube Next",
      downloaderCode: "79015",
      category: "PLAYERS",
      appVersion: "v24.0",
      deviceTarget: "ALL",
      notes: "Actualizado para celular y TV",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user cannot self-verify or self-pin on update
  await assertFails(
    postRef.update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    postRef.update({
      pinned: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Copy counter +1 succeeds, +5 fails
  await assertSucceeds(
    postRef.update({
      copiesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    postRef.update({
      copiesCount: 6,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bookmarks CRUD
  const bookmarkRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks")
    .doc("post_1");
  await assertSucceeds(
    bookmarkRef.set({
      postId: "post_1",
      createdAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertSucceeds(bookmarkRef.delete());
});

test("Security bounds: reject non-admin self-verified/pinned create, invalid category, ghost fields, and spoofed admin email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, GOOGLE_TOKEN).firestore();
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("self_ver")
      .set(validPostPayload(ALICE_UID, { verified: true }))
  );
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("self_pin")
      .set(validPostPayload(ALICE_UID, { pinned: true }))
  );
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("bad_cat")
      .set(validPostPayload(ALICE_UID, { category: "HACKED" }))
  );
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("bad_device")
      .set(validPostPayload(ALICE_UID, { deviceTarget: "FRIDGE" }))
  );
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("long_notes")
      .set(validPostPayload(ALICE_UID, { notes: "a".repeat(141) }))
  );
  await assertFails(
    aliceDb
      .collection("code_posts")
      .doc("ghost")
      .set(validPostPayload(ALICE_UID, { extraField: "nope" }))
  );

  // Email spoofing test: admin email WITHOUT email_verified MUST be rejected
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofedAdminDb
      .collection("app_config")
      .doc("global")
      .set(validRemoteConfigPayload())
  );
});

test("Admin RBAC: verified admin manages app_config, moderates posts, bans/unbans users; banned user blocked from writing", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("code_posts")
      .doc("bob_post")
      .set(validPostPayload(BOB_UID, { authorName: "Bob" }));
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
      ...GOOGLE_TOKEN,
    })
    .firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, GOOGLE_TOKEN).firestore();

  // Regular user cannot write app_config or list banned_users
  await assertFails(
    bobDb.collection("app_config").doc("global").set(validRemoteConfigPayload())
  );
  await assertFails(bobDb.collection("banned_users").get());

  // Verified admin can write app_config/global (and unsafe javascript: URL is rejected)
  await assertFails(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validRemoteConfigPayload({ updateUrl: "javascript:alert(1)" }))
  );
  await assertSucceeds(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validRemoteConfigPayload())
  );
  // Signed-in user can read app_config/global
  await assertSucceeds(bobDb.collection("app_config").doc("global").get());

  // Verified admin can verify, pin, and reset reports on Bob's post
  await assertSucceeds(
    adminDb.collection("code_posts").doc("bob_post").update({
      verified: true,
      pinned: true,
      reportsCount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin can ban Bob (cannot ban self)
  await assertFails(
    adminDb.collection("banned_users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      userName: "Admin",
      reason: "Self ban",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("banned_users").doc(BOB_UID).set({
      userId: BOB_UID,
      userName: "Bob",
      reason: "Spam de códigos falsos",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob can read his own ban record, but CANNOT create new posts while banned
  await assertSucceeds(bobDb.collection("banned_users").doc(BOB_UID).get());
  await assertFails(
    bobDb
      .collection("code_posts")
      .doc("bob_spam")
      .set(validPostPayload(BOB_UID, { authorName: "Bob" }))
  );

  // Admin can delete Bob's spam post and unban Bob
  await assertSucceeds(adminDb.collection("code_posts").doc("bob_post").delete());
  await assertSucceeds(adminDb.collection("banned_users").doc(BOB_UID).delete());
});

test("Atomic hearts and broken-code reports: valid WriteBatches succeed; non-atomic or duplicate attempts fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    // Seed a legacy post WITHOUT copiesCount/reportsCount to verify backward compatibility!
    await context.firestore().collection("code_posts").doc("legacy_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      appName: "Legacy App",
      downloaderCode: "112233",
      heartsCount: 0,
      visibility: "public",
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID, GOOGLE_TOKEN).firestore();
  const postRef = bobDb.collection("code_posts").doc("legacy_post");
  const heartRef = bobDb
    .collection("users")
    .doc(BOB_UID)
    .collection("hearts")
    .doc("legacy_post");
  const reportRef = bobDb
    .collection("users")
    .doc(BOB_UID)
    .collection("reports")
    .doc("legacy_post");

  // Atomic heart add & remove
  const addHeartBatch = bobDb.batch();
  addHeartBatch.set(heartRef, {
    postId: "legacy_post",
    createdAt: new Date(Date.now() - 1000),
  });
  addHeartBatch.update(postRef, {
    heartsCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(addHeartBatch.commit());

  const removeHeartBatch = bobDb.batch();
  removeHeartBatch.delete(heartRef);
  removeHeartBatch.update(postRef, {
    heartsCount: 0,
    updatedAt: new Date(Date.now() - 800),
  });
  await assertSucceeds(removeHeartBatch.commit());

  // Non-atomic report increment fails
  await assertFails(
    postRef.update({
      reportsCount: 1,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Atomic broken-code report on legacy post succeeds
  const reportBatch = bobDb.batch();
  reportBatch.set(reportRef, {
    postId: "legacy_post",
    createdAt: new Date(Date.now() - 600),
  });
  reportBatch.update(postRef, {
    reportsCount: 1,
    updatedAt: new Date(Date.now() - 600),
  });
  await assertSucceeds(reportBatch.commit());

  // Duplicate report by same user fails
  const dupReportBatch = bobDb.batch();
  dupReportBatch.set(reportRef, {
    postId: "legacy_post",
    createdAt: new Date(Date.now() - 500),
  });
  dupReportBatch.update(postRef, {
    reportsCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(dupReportBatch.commit());

  // Copy counter +1 on legacy post succeeds
  await assertSucceeds(
    postRef.update({
      copiesCount: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Public profiles: owner can create/update with valid Telegram & HTTPS photo; invalid URLs and cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, GOOGLE_TOKEN).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, GOOGLE_TOKEN).firestore();

  const validProfile = {
    userId: ALICE_UID,
    displayName: "Alice TV",
    photoUrl: "https://example.com/avatar.png",
    avatarPreset: "TV",
    telegramUrl: "https://t.me/alice_apps",
    visibility: "public",
    updatedAt: new Date(Date.now() - 1000),
  };

  // Owner create succeeds
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validProfile)
  );

  // Filtered public list query succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("public_profiles").get());

  // Non-Telegram URL in telegramUrl MUST fail
  await assertFails(
    aliceDb
      .collection("public_profiles")
      .doc(ALICE_UID)
      .set({ ...validProfile, telegramUrl: "https://evil.com/phish" })
  );

  // Non-HTTPS photoUrl MUST fail
  await assertFails(
    aliceDb
      .collection("public_profiles")
      .doc(ALICE_UID)
      .set({ ...validProfile, photoUrl: "javascript:alert(1)" })
  );

  // Bob cannot overwrite Alice's profile
  await assertFails(
    bobDb
      .collection("public_profiles")
      .doc(ALICE_UID)
      .set({ ...validProfile, displayName: "Hijacked" })
  );
});

test("Anonymous user: can read feed, interact (hearts/bookmarks/copies/reports), and save profile, but CANNOT publish/edit/delete code_posts", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("code_posts")
      .doc("community_post")
      .set(validPostPayload(ALICE_UID));
    await context
      .firestore()
      .collection("app_config")
      .doc("global")
      .set(validRemoteConfigPayload());
  });

  const anonDb = testEnv.authenticatedContext(ANON_UID, ANON_TOKEN).firestore();

  // Anonymous CAN read feed and app_config
  await assertSucceeds(
    anonDb.collection("code_posts").where("visibility", "==", "public").get()
  );
  await assertSucceeds(anonDb.collection("app_config").doc("global").get());

  // Anonymous CAN save their own public profile (guest name, avatar, Telegram)
  await assertSucceeds(
    anonDb.collection("public_profiles").doc(ANON_UID).set({
      userId: ANON_UID,
      displayName: "Invitado Carlos",
      photoUrl: "",
      avatarPreset: "DOWNLOAD",
      telegramUrl: "",
      visibility: "public",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anonymous CANNOT publish new code_posts
  await assertFails(
    anonDb
      .collection("code_posts")
      .doc("anon_post")
      .set(validPostPayload(ANON_UID, { authorName: "Invitado Carlos" }))
  );

  // Anonymous CAN heart, bookmark, and copy an existing post
  const postRef = anonDb.collection("code_posts").doc("community_post");
  const heartRef = anonDb
    .collection("users")
    .doc(ANON_UID)
    .collection("hearts")
    .doc("community_post");
  const heartBatch = anonDb.batch();
  heartBatch.set(heartRef, {
    postId: "community_post",
    createdAt: new Date(Date.now() - 800),
  });
  heartBatch.update(postRef, {
    heartsCount: 1,
    updatedAt: new Date(Date.now() - 800),
  });
  await assertSucceeds(heartBatch.commit());

  await assertSucceeds(
    postRef.update({
      copiesCount: 1,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  await assertSucceeds(
    anonDb
      .collection("users")
      .doc(ANON_UID)
      .collection("bookmarks")
      .doc("community_post")
      .set({
        postId: "community_post",
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Anonymous CANNOT delete posts or write app_config
  await assertFails(postRef.delete());
  await assertFails(
    anonDb.collection("app_config").doc("global").set(validRemoteConfigPayload())
  );
});

test("Verified creators: only admin can verify/revoke creators and modders; regular, anonymous, and unauthenticated writes fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, GOOGLE_TOKEN).firestore();
  const anonDb = testEnv.authenticatedContext(ANON_UID, ANON_TOKEN).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
      ...GOOGLE_TOKEN,
    })
    .firestore();

  const validModderPayload = {
    userId: ALICE_UID,
    displayName: "Alice Mods",
    badgeType: "MODDER",
    visibility: "public",
    verifiedAt: new Date(Date.now() - 1000),
  };

  // Unauthenticated cannot read or write verified_creators
  await assertFails(
    unauthDb.collection("verified_creators").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("verified_creators").doc(ALICE_UID).set(validModderPayload)
  );

  // Regular Google user CANNOT self-verify
  await assertFails(
    aliceDb.collection("verified_creators").doc(ALICE_UID).set(validModderPayload)
  );

  // Anonymous user CANNOT self-verify
  await assertFails(
    anonDb.collection("verified_creators").doc(ANON_UID).set({
      ...validModderPayload,
      userId: ANON_UID,
      displayName: "Fake Modder",
    })
  );

  // Admin CANNOT write invalid badgeType
  await assertFails(
    adminDb.collection("verified_creators").doc(ALICE_UID).set({
      ...validModderPayload,
      badgeType: "VIP_FAKE",
    })
  );

  // Admin CAN verify Alice as MODDER and update to CREATOR
  await assertSucceeds(
    adminDb.collection("verified_creators").doc(ALICE_UID).set(validModderPayload)
  );
  await assertSucceeds(
    adminDb.collection("verified_creators").doc(ALICE_UID).set({
      ...validModderPayload,
      badgeType: "CREATOR",
      verifiedAt: new Date(Date.now() - 500),
    })
  );

  // Signed-in Google & Anonymous users CAN list with visibility == 'public'; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("verified_creators").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    anonDb.collection("verified_creators").where("visibility", "==", "public").get()
  );
  await assertFails(aliceDb.collection("verified_creators").get());

  // Regular user CANNOT revoke verification; Admin CAN revoke
  await assertFails(aliceDb.collection("verified_creators").doc(ALICE_UID).delete());
  await assertSucceeds(adminDb.collection("verified_creators").doc(ALICE_UID).delete());
});


