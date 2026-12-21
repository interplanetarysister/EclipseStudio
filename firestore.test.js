const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_eclipse_1";
const BOB_UID = "bob_eclipse_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCampaignPayload(uid, override = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Solar Microgrid for Valley Schools",
    organizer: "Helios Community Trust",
    category: "CLIMATE",
    story: "Bringing clean resilient solar power to 3 rural schools.",
    goalAmount: 50000,
    raisedAmount: 18500,
    deadline: "2027-03-31",
    donationUrl: "https://example.org/solar",
    talkingPoints: ["Powers 3 classrooms", "Cuts outages by 90%"],
    milestones: ["$25k unlocks inverters", "$50k completes install"],
    accentKey: "CORONA",
    coverDrawableKey: "img_template_solar",
    starterTemplate: false,
    createdAt: ts,
    updatedAt: ts,
    ...override,
  };
}

function validAssetPayload(uid, override = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    campaignId: "camp_1",
    assetType: "POST",
    platformPresetId: "ig_reel",
    title: "Launch Reel Copy",
    hook: "What happens when a school loses power during exams?",
    caption: "Help us light up three valley schools with solar microgrids.",
    cta: "Tap the link in bio to fund 1 hour of sunlight.",
    hashtags: ["#CleanEnergy", "#CommunitySolar"],
    scriptBeats: ["Scene 1: Night sky over school", "Scene 2: Panels glow"],
    localFileName: "",
    mimeType: "text/plain",
    aspectRatioLabel: "9:16",
    width: 1080,
    height: 1920,
    durationMs: 15000,
    status: "DRAFT",
    sharedPlatforms: [],
    createdAt: ts,
    updatedAt: ts,
    ...override,
  };
}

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

test("Unauthenticated users cannot list, read, or write campaigns or assets", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("campaigns").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("campaigns").doc("c1").set(validCampaignPayload(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("assets").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("assets").doc("a1").set(validAssetPayload(ALICE_UID)));
});

test("Owner can create, list, partially update, and delete campaigns", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1");

  await assertSucceeds(ref.set(validCampaignPayload(ALICE_UID)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("campaigns").get());
  await assertSucceeds(
    ref.update({
      raisedAmount: 22000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      ghostField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Cross-user access to campaigns and assets is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("campaigns").doc("b_camp").set(validCampaignPayload(BOB_UID));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("assets").doc("b_asset").set(validAssetPayload(BOB_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("campaigns").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("campaigns").doc("b_camp").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("assets").doc("b_asset").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("assets").doc("b_asset").delete());
});

test("Owner can create, update status, and delete assets with strict validation", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("assets").doc("asset_1");

  await assertSucceeds(ref.set(validAssetPayload(ALICE_UID)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("assets").get());
  await assertSucceeds(
    ref.update({
      status: "SHARED",
      sharedPlatforms: ["instagram"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject invalid status enum
  await assertFails(ref.update({ status: "INVALID", updatedAt: new Date(Date.now() - 500) }));
  // Reject extra id key on create
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("assets").doc("asset_bad").set(
      validAssetPayload(ALICE_UID, { id: "asset_bad" })
    )
  );
  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("assets").doc("asset_future").set(
      validAssetPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) })
    )
  );
  await assertSucceeds(ref.delete());
});

test("Campaign validation rejects invalid category and oversized title", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("campaigns").doc("bad_cat").set(
      validCampaignPayload(ALICE_UID, { category: "CRYPTO" })
    )
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("campaigns").doc("bad_title").set(
      validCampaignPayload(ALICE_UID, { title: "A".repeat(121) })
    )
  );
});

test("String lists validate EVERY element, not just the first", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = db.collection("users").doc(ALICE_UID).collection("campaigns");
  // Mixed-type list: first element is a string, second is not.
  await assertFails(col.doc("mixed_tp").set(
    validCampaignPayload(ALICE_UID, { talkingPoints: ["ok", 42] })
  ));
  await assertFails(col.doc("mixed_ms").set(
    validCampaignPayload(ALICE_UID, { milestones: ["ok", "ok", { nested: true }] })
  ));
  // Over-long element anywhere in the list.
  await assertFails(col.doc("long_tp").set(
    validCampaignPayload(ALICE_UID, { talkingPoints: ["ok", "x".repeat(241)] })
  ));
  // All-string list at the caps succeeds.
  await assertSucceeds(col.doc("good_list").set(
    validCampaignPayload(ALICE_UID, { talkingPoints: ["a", "b".repeat(240)] })
  ));

  const assets = db.collection("users").doc(ALICE_UID).collection("assets");
  await assertFails(assets.doc("mixed_tags").set(
    validAssetPayload(ALICE_UID, { hashtags: ["#ok", 7] })
  ));
  await assertFails(assets.doc("mixed_beats").set(
    validAssetPayload(ALICE_UID, { scriptBeats: ["ok", null] })
  ));
  await assertFails(assets.doc("mixed_platforms").set(
    validAssetPayload(ALICE_UID, { sharedPlatforms: ["instagram", false] })
  ));
});

test("donationUrl must be empty or a public https URL", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = db.collection("users").doc(ALICE_UID).collection("campaigns");
  for (const [id, url] of [
    ["js_url", "javascript:alert(1)"],
    ["data_url", "data:text/html;base64,SGVsbG8="],
    ["http_url", "http://example.org/give"],
    ["cred_url", "https://user:pass@example.org/give"],
    ["space_url", "https://exa mple.org/give"],
    ["local_url", "https://localhost/give"],
    ["bare_host", "https://example/give"],
  ]) {
    await assertFails(col.doc(id).set(validCampaignPayload(ALICE_UID, { donationUrl: url })));
  }
  await assertSucceeds(col.doc("empty_url").set(
    validCampaignPayload(ALICE_UID, { donationUrl: "" })
  ));
  await assertSucceeds(col.doc("https_url").set(
    validCampaignPayload(ALICE_UID, { donationUrl: "https://www.gofundme.com/f/example?src=share" })
  ));
});

test("localFileName must be empty or a safe basename", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = db.collection("users").doc(ALICE_UID).collection("assets");
  for (const [id, name] of [
    ["traversal", "../shared_prefs/secret.xml"],
    ["dotdot", ".."],
    ["subdir", "sub/dir/file.png"],
    ["backslash", "..\\file.png"],
    ["absolute", "/data/data/app/file.png"],
    ["hidden", ".hidden.png"],
    ["double_dot", "file..png"],
    ["space_name", "my file.png"],
  ]) {
    await assertFails(col.doc(id).set(validAssetPayload(ALICE_UID, { localFileName: name })));
  }
  await assertSucceeds(col.doc("empty_name").set(
    validAssetPayload(ALICE_UID, { localFileName: "" })
  ));
  await assertSucceeds(col.doc("good_name").set(
    validAssetPayload(ALICE_UID, { localFileName: "img_1735000000000.png" })
  ));
});

test("Maximum-size asset lists still pass (expression-limit regression)", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("assets").doc("max_asset").set(
      validAssetPayload(ALICE_UID, {
        hashtags: Array(20).fill("#tag"),
        scriptBeats: Array(12).fill("beat"),
        sharedPlatforms: Array(8).fill("instagram"),
        localFileName: "img_1735000000000.png",
      })
    )
  );
});

test("Maximum-size campaign lists still pass (expression-limit regression)", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("campaigns").doc("max_campaign").set(
      validCampaignPayload(ALICE_UID, {
        talkingPoints: Array(12).fill("point"),
        milestones: Array(12).fill("milestone"),
      })
    )
  );
});
