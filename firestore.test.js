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

test("Unauthenticated users cannot read or write any user collection or referral", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("referrals").doc("TP-ALICE1").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("gallery").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set({
      title: "Hack",
      content: "Test",
      sourceTool: "notes",
      pinned: false,
      tags: [],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile, Rebels balance bounds, theme/language, and referral verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  //Starter rebels must be 100
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      darkTheme: true,
      themeAccent: "indigo_cyan",
      appLanguage: "en",
      rebelsBalance: 9999,
      referralCode: "TP-ALICE1",
      totalReferrals: 0,
      streakCount: 1,
      lastActiveDate: "2026-11-27",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      darkTheme: true,
      themeAccent: "indigo_cyan",
      appLanguage: "en",
      rebelsBalance: 100,
      referralCode: "TP-ALICE1",
      totalReferrals: 0,
      streakCount: 1,
      lastActiveDate: "2026-11-27",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Register referral code for Alice and Bob
  await assertSucceeds(
    aliceDb.collection("referrals").doc("TP-ALICE1").set({
      ownerUid: ALICE_UID,
      code: "TP-ALICE1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Builder",
      darkTheme: true,
      themeAccent: "emerald_teal",
      appLanguage: "es",
      rebelsBalance: 100,
      referralCode: "TP-BOB456",
      totalReferrals: 0,
      streakCount: 1,
      lastActiveDate: "2026-11-27",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Listing referrals must fail
  await assertFails(bobDb.collection("referrals").get());
  // Getting Alice's referral code succeeds
  await assertSucceeds(bobDb.collection("referrals").doc("TP-ALICE1").get());

  // Bob claims Alice's referral (+500 Rebels)
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      referredBy: "TP-ALICE1",
      rebelsBalance: 600,
      totalReferrals: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot self-refer
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredBy: "TP-ALICE1",
      rebelsBalance: 600,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot grant +500 without a referral claim
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rebelsBalance: 600,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can earn +250 (video ad) and spend Rebels and change theme/language/bio
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rebelsBalance: 350,
      themeAccent: "crimson_amber",
      appLanguage: "fr",
      darkTheme: false,
      bio: "Typography designer building with Texpark AI.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bio exceeding 280 chars must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "x".repeat(281),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cloud Gallery: owner CRUD, category enum validation, folder organization, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery").doc("gal_1").set({
      title: "Beacon 3D Concept",
      assetCategory: "ASSET_3D",
      sourceForge: "3D_FORGE",
      folderName: "3D Concepts",
      prompt: "Sci-fi cyan beacon tower",
      previewText: "3 parts • Wireframe & OBJ",
      payloadJson: "{\"title\":\"Beacon\",\"summary\":\"Tower\",\"primitives\":[]}",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery").doc("gal_1").update({
      folderName: "Hero Showcase",
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid assetCategory must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gallery").doc("gal_bad").set({
      title: "Invalid",
      assetCategory: "UNKNOWN_TYPE",
      sourceForge: "IMAGE_FORGE",
      folderName: "All Creations",
      prompt: "test",
      previewText: "test",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gallery").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gallery").doc("gal_1").delete()
  );
});

test("Notes Vault, BrandKit, CustomStyles, History, and SlideDecks adhere strictly to Kotlin schemas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      title: "Launch Hook",
      content: "Bold typography opens scroll-stopping carousels.",
      sourceTool: "brainstorm",
      pinned: true,
      tags: ["hooks", "launch"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("brandKit").doc("default").set({
      brandName: "Texpark Studio",
      tagline: "Type meets intelligence.",
      audience: "Mobile creators & founders",
      voiceTone: "Crisp, modern, visionary",
      primaryHex: "#4F46E5",
      accentHex: "#22D3EE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customStyles").doc("style_1").set({
      name: "Cyan Editorial",
      headingFontKey: "playfair_display",
      bodyFontKey: "plus_jakarta_sans",
      fontSizeSp: 28,
      letterSpacingSp: 1.5,
      paletteKey: "indigo_cyan",
      alignment: "CENTER",
      sampleText: "Design with intent.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("hist_1").set({
      toolType: "TEXT_TO_MUSIC",
      prompt: "Lo-fi cyan synthwave loop at 96 BPM",
      summary: "96 BPM • C Minor • 4-bar chord loop",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Removed Content Planner collection should fail under default-deny rules
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plans").doc("plan_1").set({
      title: "Reel typography breakdown",
      platform: "Instagram",
      scheduledDate: "2026-11-29",
      status: "DRAFT",
      notes: "Use Playfair + Outfit pairing",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_1").set({
      title: "5 Font Rules",
      themeKey: "midnight_indigo",
      slides: ["Hook: Stop using default fonts", "Pair contrast weights"],
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Rebels Ledger: owner append-only create & list succeed, updates and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").doc("led_1").set({
      delta: -2,
      balanceAfter: 98,
      actionLabel: "Texpark AI Chat",
      toolType: "TEXPARK_AI_CHAT",
      entryType: "SPEND",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").get()
  );

  // Update must fail (append-only ledger)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").doc("led_1").update({
      delta: 100,
    })
  );

  // Invalid zero delta or bad entryType must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").doc("led_bad").set({
      delta: 0,
      balanceAfter: 98,
      actionLabel: "Invalid",
      toolType: "STUDIO",
      entryType: "FREE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").doc("led_2").set({
      delta: 500,
      balanceAfter: 598,
      actionLabel: "Spoof",
      toolType: "REFERRAL_BONUS",
      entryType: "CREDIT",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Daily Streak Bonus: consecutive login increments streak & credits Rebels, invalid jumps/dates fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      darkTheme: true,
      themeAccent: "indigo_cyan",
      appLanguage: "en",
      rebelsBalance: 100,
      referralCode: "TP-ALICE1",
      totalReferrals: 0,
      streakCount: 1,
      bestStreak: 1,
      lastActiveDate: "2026-11-27",
      lastStreakBonusRebels: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Day 1 streak bonus (+15 Rebels) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 1,
      bestStreak: 1,
      lastActiveDate: "2026-11-27",
      lastStreakRewardDate: "2026-11-27",
      lastStreakBonusRebels: 15,
      rebelsBalance: 115,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Day 2 consecutive streak bonus (+25 Rebels) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 2,
      bestStreak: 2,
      lastActiveDate: "2026-11-28",
      lastStreakRewardDate: "2026-11-28",
      lastStreakBonusRebels: 25,
      rebelsBalance: 140,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ledger entry for daily streak credit succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rebelsLedger").doc("streak_2").set({
      delta: 25,
      balanceAfter: 140,
      actionLabel: "Day 2 Login Streak Bonus",
      toolType: "DAILY_STREAK",
      entryType: "CREDIT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Jumping streak from 2 to 7 in one step must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 7,
      bestStreak: 7,
      lastActiveDate: "2026-11-29",
      lastStreakRewardDate: "2026-11-29",
      lastStreakBonusRebels: 100,
      rebelsBalance: 240,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Exceeding max 100 Rebels on a streak claim must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 3,
      lastActiveDate: "2026-11-29",
      lastStreakRewardDate: "2026-11-29",
      lastStreakBonusRebels: 100,
      rebelsBalance: 400,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Malformed lastStreakRewardDate must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastStreakRewardDate: "tomorrow",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Realtime AI Chat Threads & Messages: owner CRUD, ordered sequence, role validation, and cross-user denial", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 2000);

  // Unauthenticated access fails
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chatThreads").get()
  );

  // Owner creates a chat thread
  const threadRef = aliceDb.collection("users").doc(ALICE_UID).collection("chatThreads").doc("thread_1");
  await assertSucceeds(
    threadRef.set({
      title: "Explain quantum entanglement",
      preview: "Explain quantum entanglement simply",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner appends user and model messages with sequence numbers
  await assertSucceeds(
    threadRef.collection("messages").doc("msg_1").set({
      role: "user",
      text: "Explain quantum entanglement simply",
      hasImage: false,
      sequence: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    threadRef.collection("messages").doc("msg_2").set({
      role: "model",
      text: "Quantum entanglement links two particles so their states correlate instantly.",
      hasImage: false,
      sequence: 1,
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Owner updates thread summary and lists ordered messages
  await assertSucceeds(
    threadRef.update({
      preview: "Quantum entanglement links two particles...",
      messageCount: 2,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    threadRef.collection("messages").orderBy("sequence", "asc").get()
  );

  // Invalid role must fail
  await assertFails(
    threadRef.collection("messages").doc("msg_bad").set({
      role: "system_admin",
      text: "Injected role",
      hasImage: false,
      sequence: 2,
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Immutable role/sequence change on update must fail
  await assertFails(
    threadRef.collection("messages").doc("msg_2").update({
      role: "user",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write/delete must fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chatThreads").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chatThreads").doc("thread_1").collection("messages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chatThreads").doc("thread_1").delete()
  );

  // Owner can delete messages and thread
  await assertSucceeds(threadRef.collection("messages").doc("msg_1").delete());
  await assertSucceeds(threadRef.collection("messages").doc("msg_2").delete());
  await assertSucceeds(threadRef.delete());
});
