const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Neon Tokyo Reel Clone",
    sourceUrl: "https://www.instagram.com/reel/Cx12345abc/",
    platform: "INSTAGRAM",
    status: "READY",
    durationSec: 12.5,
    aspectRatio: "9:16",
    resolution: "1080x1920",
    fps: 30,
    bpm: 124,
    summary: "Fast twilight city cuts synced to an upbeat electronic drop.",
    colorGradeName: "Teal & Amber Night",
    paletteHexes: ["#0E1117", "#22E3C9", "#FFAA33"],
    brightness: 0.05,
    contrast: 1.15,
    saturation: 1.2,
    temperature: -0.1,
    shots: [
      {
        index: 0,
        startSec: 0.0,
        endSec: 2.5,
        durationSec: 2.5,
        transition: "Hard Cut",
        cameraMotion: "Slow Zoom In",
        shotType: "Wide Establishing",
        subject: "Wet neon alleyway",
        framing: "Low-angle centered",
        howToShoot: "Hold steady at knee height and slowly walk forward.",
        assignedClipUri: "",
        assignedLabel: "",
        overlayText: "TOKYO NIGHTS",
        textAnimation: "Pop",
        speedFactor: 1.0,
      },
    ],
    beatMarkersSec: [0.0, 0.48, 0.96, 1.45, 1.93],
    blueprintJson: '{"title":"Neon Tokyo Reel Clone"}',
    notes: "Shoot near dusk for wet asphalt reflections.",
    matchScore: 0,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated user cannot read or write projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
});

test("Owner can create, list, partially update, and delete project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  await assertSucceeds(
    projectsRef.doc("proj_1").set(validProjectPayload(ALICE_UID))
  );

  // Matches Kotlin ProjectRepository.observeProjects() query
  await assertSucceeds(projectsRef.orderBy("updatedAt", "desc").get());

  // Partial update preserves userId and createdAt
  await assertSucceeds(
    projectsRef.doc("proj_1").update({
      title: "Updated Reel Clone",
      matchScore: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    projectsRef.doc("proj_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    projectsRef.doc("proj_2").set({
      ...validProjectPayload(ALICE_UID),
      id: "proj_2",
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    projectsRef.doc("proj_3").set({
      ...validProjectPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(projectsRef.doc("proj_1").delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .set(validProjectPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProjects = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("projects");

  await assertFails(bobProjects.get());
  await assertFails(bobProjects.doc("bob_proj").get());
  await assertFails(
    bobProjects.doc("bob_proj").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobProjects.doc("bob_proj").delete());
});

test("Invalid enum, oversized strings, and out-of-range metrics fail validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  await assertFails(
    projectsRef
      .doc("bad_platform")
      .set(validProjectPayload(ALICE_UID, { platform: "UNKNOWN_APP" }))
  );
  await assertFails(
    projectsRef
      .doc("bad_score")
      .set(validProjectPayload(ALICE_UID, { matchScore: 150 }))
  );
  await assertFails(
    projectsRef
      .doc("bad_title")
      .set(validProjectPayload(ALICE_UID, { title: "x".repeat(121) }))
  );
  await assertFails(
    projectsRef
      .doc("bad_user")
      .set(validProjectPayload(ALICE_UID, { userId: BOB_UID }))
  );
});
