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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alice",
    avatarId: 0,
    coins: 2000,
    gems: 25,
    xp: 0,
    level: 1,
    gamesPlayed: 0,
    wins: 0,
    captures: 0,
    sixesRolled: 0,
    snakesWins: 0,
    currentStreak: 0,
    bestStreak: 0,
    selectedTheme: "royal",
    selectedDice: "ivory",
    selectedToken: "pawn",
    unlockedThemes: ["royal"],
    unlockedDice: ["ivory"],
    unlockedTokens: ["pawn"],
    dailyStreak: 0,
    lastDailyClaimDate: "",
    lastSpinDate: "",
    soundEnabled: true,
    vibrationEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(hostUid, code, isPrivate, ts) {
  return {
    roomCode: code,
    hostId: hostUid,
    gameVariant: "CLASSIC",
    entryFee: 100,
    maxPlayers: 2,
    privateRoom: isPrivate,
    status: "waiting",
    players: [{ uid: hostUid, name: "Alice", avatarId: 0, colorIndex: 0 }],
    playerUids: [hostUid],
    currentTurnIndex: 0,
    diceValue: 1,
    diceRolled: false,
    consecutiveSixes: 0,
    positions: Array(16).fill(-1),
    winnerUid: "",
    lastChatText: "",
    lastChatSender: "",
    lastChatEmoji: "",
    lastChatSeq: 0,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write users, leaderboard, or rooms", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(db.collection("leaderboard").where("wins", ">=", 0).get());
  await assertFails(db.collection("rooms").doc("ABC123").get());
});

test("Owner can create and update own profile; cross-user denied; extra id field denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 999999 }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  const bad = validProfile(BOB_UID, ts);
  bad.id = BOB_UID;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(bad));
});

test("Leaderboard allows signed-in filtered query and owner writes only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarId: 0,
      wins: 3,
      gamesPlayed: 5,
      coins: 2400,
      level: 2,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard").where("wins", ">=", 0).get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ wins: 999 }));
});

test("Rooms support create, public query, join, play, terminal lock, and deny unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("rooms").doc("PUB234").set(validRoom(ALICE_UID, "PUB234", false, ts)));
  await assertSucceeds(
    bobDb.collection("rooms").where("privateRoom", "==", false).where("status", "==", "waiting").get()
  );
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("PUB234").update({
      players: [
        { uid: ALICE_UID, name: "Alice", avatarId: 0, colorIndex: 0 },
        { uid: BOB_UID, name: "Bob", avatarId: 1, colorIndex: 2 },
      ],
      playerUids: [ALICE_UID, BOB_UID],
      status: "playing",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Alice rolls and finishes
  await assertSucceeds(
    aliceDb.collection("rooms").doc("PUB234").update({
      diceValue: 6,
      diceRolled: true,
      status: "finished",
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock rejects further updates
  await assertFails(
    bobDb.collection("rooms").doc("PUB234").update({
      winnerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
