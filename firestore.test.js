const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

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

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validUserProfile(uid) {
  const now = pastTime(3000);
  return {
    userId: uid,
    clubName: "Marisel FC",
    clubCode: "MFC",
    coins: 1500,
    division: 1,
    seasonNumber: 1,
    matchday: 1,
    trophies: 0,
    careerGoals: 0,
    mpWins: 0,
    formation: "4-3-3",
    teamOvr: 70,
    createdAt: now,
    updatedAt: now,
  };
}

function validMatchRoom(hostUid) {
  const now = pastTime(3000);
  return {
    roomCode: "MRL742",
    hostUid,
    hostClubName: "Marisel FC",
    hostClubCode: "MFC",
    hostTeamOvr: 72,
    hostScore: 0,
    guestScore: 0,
    status: "WAITING",
    participantUids: [hostUid],
    ballX: 0.5,
    ballY: 0.5,
    hostPlayerX: 0.5,
    hostPlayerY: 0.7,
    guestPlayerX: 0.5,
    guestPlayerY: 0.3,
    matchMinute: 0,
    lastEvent: "Waiting for opponent...",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauth.collection("club_rankings").where("isPublic", "==", true).get());
  await assertFails(unauth.collection("match_rooms").where("status", "==", "WAITING").get());
});

test("UserClubProfile: owner create/update succeeds; cross-user, ghost fields, and createdAt tamper fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      coins: 2100,
      mpWins: 1,
      updatedAt: pastTime(500),
    })
  );

  // Reject ghost field & createdAt overwrite
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ coins: 99999, updatedAt: pastTime(100) }));
});

test("CloudPlayers subcollection: owner CRUD succeeds; cross-user fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime(2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("players").doc("p_10").set({
      userId: ALICE_UID,
      playerId: 10,
      name: "M. Sterling",
      position: "FWD",
      ovr: 76,
      isStarter: true,
      slotIndex: 9,
      goalsScored: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("players").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("players").get());
});

test("ClubRankings: filtered public query succeeds; unfiltered query and cross-user write fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime(2000);

  await assertSucceeds(
    alice.collection("club_rankings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      clubName: "Marisel FC",
      clubCode: "MFC",
      division: 1,
      teamOvr: 74,
      trophies: 1,
      mpWins: 4,
      careerGoals: 18,
      isPublic: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bob.collection("club_rankings").where("isPublic", "==", true).get());
  await assertFails(bob.collection("club_rankings").get());
  await assertFails(
    bob.collection("club_rankings").doc(ALICE_UID).update({
      mpWins: 99,
      updatedAt: pastTime(200),
    })
  );
});

test("MatchRooms: host create, guest join, live sync, terminal lock, and query filters", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Host creates WAITING room
  await assertSucceeds(alice.collection("match_rooms").doc("room_1").set(validMatchRoom(ALICE_UID)));

  // Waiting rooms query & participant query succeed; unfiltered query fails
  await assertSucceeds(bob.collection("match_rooms").where("status", "==", "WAITING").get());
  await assertSucceeds(alice.collection("match_rooms").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(bob.collection("match_rooms").get());

  // Guest joins WAITING -> PLAYING
  await assertSucceeds(
    bob.collection("match_rooms").doc("room_1").update({
      guestUid: BOB_UID,
      guestClubName: "Bob United",
      guestClubCode: "BOB",
      guestTeamOvr: 71,
      participantUids: [ALICE_UID, BOB_UID],
      status: "PLAYING",
      lastEvent: "Bob United joined! Kick-off!",
      updatedAt: pastTime(1000),
    })
  );

  // Outsider Charlie cannot read PLAYING room or inject updates
  await assertFails(charlie.collection("match_rooms").doc("room_1").get());
  await assertFails(
    charlie.collection("match_rooms").doc("room_1").update({
      guestJoyX: 0.5,
      updatedAt: pastTime(500),
    })
  );

  // Guest sends live input
  await assertSucceeds(
    bob.collection("match_rooms").doc("room_1").update({
      guestPlayerX: 0.45,
      guestPlayerY: 0.35,
      guestJoyX: -0.4,
      guestJoyY: 0.8,
      guestActionTick: 1,
      guestActionType: "PASS",
      updatedAt: pastTime(400),
    })
  );

  // Host syncs score & finishes match
  await assertSucceeds(
    alice.collection("match_rooms").doc("room_1").update({
      hostScore: 2,
      guestScore: 1,
      ballX: 0.5,
      ballY: 0.1,
      hostPlayerX: 0.5,
      hostPlayerY: 0.2,
      guestPlayerX: 0.48,
      guestPlayerY: 0.35,
      matchMinute: 90,
      lastEvent: "Full-time! Marisel FC wins 2-1!",
      status: "FINISHED",
      winnerUid: ALICE_UID,
      updatedAt: pastTime(200),
    })
  );

  // Terminal State Locking: FINISHED room rejects further updates
  await assertFails(
    alice.collection("match_rooms").doc("room_1").update({
      hostScore: 5,
      updatedAt: pastTime(100),
    })
  );
});
