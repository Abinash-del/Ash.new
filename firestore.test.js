const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trainer_1";
const BOB_UID = "bob_trainer_2";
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

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Ranger Kai",
    trainerLevel: 1,
    xp: 0,
    coins: 500,
    starterId: 25,
    pokeBalls: 20,
    greatBalls: 5,
    ultraBalls: 2,
    masterBalls: 0,
    hairStyle: 0,
    outfitColor: 0,
    capColor: 0,
    throwStyle: 0,
    activePartnerId: "starter_25",
    megaIslandUnlocked: false,
    battleWins: 0,
    duelWins: 0,
    totalCatches: 1,
    totalShinies: 0,
    megaStones: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleCreature(uid, ts) {
  return {
    userId: uid,
    speciesId: 25,
    nickname: "Pikachu",
    level: 5,
    xp: 0,
    friendship: 70,
    shiny: false,
    inTeam: true,
    megaUnlocked: false,
    maxHp: 110,
    attackStat: 55,
    defenseStat: 40,
    speedStat: 90,
    wins: 0,
    biomeCaught: "Viridian Forest",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write trainer data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get());
});

test("Owner can create and update trainer profile, creatures, pokedex, quests", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 250,
      trainerLevel: 2,
      updatedAt: updated,
    })
  );
  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creatures").doc("starter_25").set(sampleCreature(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creatures").get()
  );
  // Reject shiny flag tampering on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creatures").doc("starter_25").update({
      shiny: true,
      updatedAt: updated,
    })
  );
  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creatures").doc("extra_1").set({
      ...sampleCreature(ALICE_UID, created),
      hackedField: true,
    })
  );
  // Pokedex & Quests
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pokedex").doc("25").set({
      userId: ALICE_UID,
      speciesId: 25,
      seen: true,
      caught: true,
      shinySeen: false,
      shinyCaught: false,
      megaSeen: false,
      catchCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("catch_3").set({
      userId: ALICE_UID,
      questKey: "catch_3",
      progress: 1,
      target: 3,
      completed: false,
      claimed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation blocks reading or mutating another trainer's data", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(sampleProfile(BOB_UID, ts));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("creatures").doc("c1").set(sampleCreature(BOB_UID, ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ coins: 99999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("creatures").get());
});

test("Leaderboard enforces owner writes and explicit PUBLIC list query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      visibility: "PUBLIC",
      trainerName: "Ranger Kai",
      trainerLevel: 12,
      battleWins: 8,
      duelWins: 3,
      pokedexCount: 6,
      shinyCount: 1,
      updatedAt: ts,
    })
  );
  // Cannot spoof another player's leaderboard entry
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      visibility: "PUBLIC",
      trainerName: "Fake",
      trainerLevel: 50,
      battleWins: 999,
      duelWins: 999,
      pokedexCount: 12,
      shinyCount: 12,
      updatedAt: ts,
    })
  );
  // Filtered query matches rule
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );
  // Unfiltered query must fail
  await assertFails(aliceDb.collection("leaderboard").get());
});
