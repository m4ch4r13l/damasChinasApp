const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_host_01";
const BOB_UID = "bob_guest_02";
const CAROL_UID = "carol_outsider_03";
const ROOM_CODE = "K7M9P2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function makeBoardState(char0 = "0", char1 = "3") {
  return char0.repeat(10) + ".".repeat(101) + char1.repeat(10);
}

function makeWaitingRoomPayload(hostUid = ALICE_UID, createdAt = pastTime(5000)) {
  return {
    roomCode: ROOM_CODE,
    hostUid,
    status: "waiting",
    maxPlayers: 2,
    memberUids: [hostUid],
    players: [
      { uid: hostUid, name: "Alice", slot: 0, cornerId: 0, host: true },
    ],
    boardState: "",
    currentTurnIndex: 0,
    currentTurnUid: hostUid,
    moveCount: 0,
    createdAt,
    updatedAt: createdAt,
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

test("Unauthenticated users cannot read, list, or create rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload()));
  await assertFails(unauthDb.collection("online_rooms").get());
  await assertFails(unauthDb.collection("online_rooms").doc(ROOM_CODE).get());
});

test("Host can create a valid waiting room, but spoofed hostUid, shadow fields, or future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );

  // Spoofed hostUid
  await assertFails(
    aliceDb.collection("online_rooms").doc("AB12CD").set({
      ...makeWaitingRoomPayload(BOB_UID),
      roomCode: "AB12CD",
    })
  );

  // Shadow field injection
  await assertFails(
    aliceDb.collection("online_rooms").doc("ZX98CV").set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: "ZX98CV",
      isVerified: true,
    })
  );

  // Future timestamp tampering
  await assertFails(
    aliceDb.collection("online_rooms").doc("FUT999").set({
      ...makeWaitingRoomPayload(ALICE_UID, new Date(Date.now() + 60000)),
      roomCode: "FUT999",
    })
  );
});

test("List queries require memberUids array-contains filter; unfiltered list fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );

  // Mirrors Kotlin repository query: .whereArrayContains("memberUids", uid)
  await assertSucceeds(
    aliceDb.collection("online_rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered scraping must fail
  await assertFails(aliceDb.collection("online_rooms").get());
});

test("Full lifecycle: guest joins, host starts, turn-enforced moves, and terminal finished lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // 1. Alice creates waiting room
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );

  // 2. Bob fetches waiting room by code and joins
  await assertSucceeds(bobDb.collection("online_rooms").doc(ROOM_CODE).get());
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1500),
    })
  );

  // 3. Carol cannot read or join a full 2-player room
  await assertFails(carolDb.collection("online_rooms").doc(ROOM_CODE).get());
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 2, host: false },
      ],
      updatedAt: pastTime(1200),
    })
  );

  // 4. Guest Bob cannot start the match; Host Alice starts it
  const initialBoard = makeBoardState("0", "3");
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "playing",
      boardState: initialBoard,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: initialBoard,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(1000),
    })
  );

  // 5. Out-of-turn move by Bob fails; valid move by Alice succeeds
  const boardAfterMove1 = "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10);

  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: boardAfterMove1,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: -1, playerSlot: 1, path: ["0,0", "0,-1"] },
      status: "playing",
      updatedAt: pastTime(800),
    })
  );

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: boardAfterMove1,
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: -1, playerSlot: 0, path: ["0,0", "0,-1"] },
      status: "playing",
      updatedAt: pastTime(800),
    })
  );

  // 6. Bob makes winning move -> status becomes finished, terminal lock blocks further updates
  const boardAfterMove2 = "." + "0".repeat(9) + "0" + ".".repeat(99) + "3" + "3".repeat(9) + ".";

  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: boardAfterMove2,
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "finished",
      winnerUid: BOB_UID,
      winnerName: "Bob",
      updatedAt: pastTime(500),
    })
  );

  // Terminal state lock: neither Alice nor Bob can mutate a finished match, and non-host cannot delete it
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      winnerName: "Tampered",
      updatedAt: pastTime(200),
    })
  );
  await assertFails(bobDb.collection("online_rooms").doc(ROOM_CODE).delete());
  // Host can clean up and delete a finished room
  await assertSucceeds(aliceDb.collection("online_rooms").doc(ROOM_CODE).delete());
});

test("Guest can leave a waiting room, and host can delete an unstarted waiting room", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1500),
    })
  );

  // Guest leaves cleanly
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
      ],
      updatedAt: pastTime(1000),
    })
  );

  // Non-host cannot delete; Host can delete waiting room
  await assertFails(bobDb.collection("online_rooms").doc(ROOM_CODE).delete());
  await assertSucceeds(aliceDb.collection("online_rooms").doc(ROOM_CODE).delete());
});

test("Host can change active color lines and seated members can choose/swap colors while waiting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Alice creates a 2-player room choosing Violet-Amber line [1, 4] and playing Amber (4)
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      activeCorners: [1, 4],
      players: [{ uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 4, host: true }],
    })
  );

  // Bob joins onto Violet (1)
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 4, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 1, host: false },
      ],
      updatedAt: pastTime(1500),
    })
  );

  // Guest Bob CANNOT change activeCorners (host-only)
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      activeCorners: [2, 5],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 2, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 5, host: false },
      ],
      updatedAt: pastTime(1200),
    })
  );

  // Guest Bob CAN swap/pick his color seat on the active line
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 1, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 4, host: false },
      ],
      updatedAt: pastTime(1100),
    })
  );

  // Host Alice CAN switch active color lines to Green-Teal [2, 5]
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      activeCorners: [2, 5],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 5, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false },
      ],
      updatedAt: pastTime(1000),
    })
  );

  // Outsider Carol cannot modify waiting room colors
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 2, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 5, host: false },
      ],
      updatedAt: pastTime(900),
    })
  );
});

test("Seated player can resign out of turn awarding victory to opponent; self-win and outsider resign fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(1500),
    })
  );

  // Outsider Carol cannot resign
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "finished",
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "resign",
      endedByUid: CAROL_UID,
      endedByName: "Carol",
      updatedAt: pastTime(1200),
    })
  );

  // Bob cannot resign and award himself victory
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "finished",
      winnerUid: BOB_UID,
      winnerName: "Bob",
      endReason: "resign",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      updatedAt: pastTime(1100),
    })
  );

  // Guest Bob cannot terminate the match without awarding a winner (host-only)
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "finished",
      endReason: "terminated",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      updatedAt: pastTime(1050),
    })
  );

  // Host cannot delete a playing room directly without ending it first
  await assertFails(aliceDb.collection("online_rooms").doc(ROOM_CODE).delete());

  // Bob can validly resign out of turn -> Alice wins and room closes
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "finished",
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "resign",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      updatedAt: pastTime(900),
    })
  );
});

test("Host can cleanly terminate an active match without winner and delete finished room", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(1500),
    })
  );

  // Host Alice terminates and closes the match
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "finished",
      endReason: "terminated",
      endedByUid: ALICE_UID,
      endedByName: "Alice",
      updatedAt: pastTime(900),
    })
  );

  // Host can delete the finished room afterward
  await assertSucceeds(aliceDb.collection("online_rooms").doc(ROOM_CODE).delete());
});

test("User profile under /users/{uid} is strictly owner-scoped and schema-validated", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const validProfile = {
    displayName: "Alice",
    avatarId: "lotus",
    boardTheme: "OBSIDIAN_JADE",
    pieceStyle: "faceted_gem",
    cpuDifficulty: "hard",
    animationsEnabled: true,
    animationSpeed: "fast",
    soundEnabled: true,
    soundVolumePercent: 85,
    updatedAt: pastTime(1000),
  };

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  // Owner can save and read valid profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write/list/delete are denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());

  // Invalid enum, out-of-range volume, or shadow field is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      pieceStyle: "unknown_skin",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      animationSpeed: "ludicrous",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      soundVolumePercent: 150,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      isAdmin: true,
    })
  );
});



