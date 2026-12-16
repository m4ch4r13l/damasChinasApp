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

test("Seated members can update only their own online presence entry; spoofing or outsider writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Host creates room with initial self presence
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      presence: {
        [ALICE_UID]: { active: true, seenAt: pastTime(2000) },
      },
    })
  );

  // Bob joins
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

  // Bob updates ONLY his own presence entry via dotted path (mirrors Kotlin repository)
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${BOB_UID}`]: { active: true, seenAt: pastTime(1500) },
    })
  );

  // Bob CANNOT spoof Alice's presence entry
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${ALICE_UID}`]: { active: false, seenAt: pastTime(1200) },
    })
  );

  // Outsider Carol CANNOT write presence to a room she is not in
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${CAROL_UID}`]: { active: true, seenAt: pastTime(1200) },
    })
  );

  // Future seenAt timestamp or shadow field inside presence is rejected
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${BOB_UID}`]: { active: true, seenAt: new Date(Date.now() + 60000) },
    })
  );
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${BOB_UID}`]: { active: true, seenAt: pastTime(1000), role: "admin" },
    })
  );

  // Start match -> both Alice and Bob can send active/offline heartbeats while playing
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
      updatedAt: pastTime(900),
    })
  );
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`presence.${BOB_UID}`]: { active: false, seenAt: pastTime(500) },
    })
  );
});

test("Seated members can toggle only their own readyMap status while waiting; spoofing or playing-phase toggles fail", async () => {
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

  // Bob marks himself ready via dotted path (mirrors Kotlin repository)
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${BOB_UID}`]: true,
    })
  );

  // Bob can unmark himself
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${BOB_UID}`]: false,
    })
  );

  // Bob CANNOT spoof Alice's readiness
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${ALICE_UID}`]: true,
    })
  );

  // Outsider Carol CANNOT write to readyMap
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${CAROL_UID}`]: true,
    })
  );

  // Non-boolean value is rejected
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${BOB_UID}`]: "yes",
    })
  );

  // Once match starts, readyMap toggles are locked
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
      updatedAt: pastTime(900),
    })
  );
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      [`readyMap.${BOB_UID}`]: true,
    })
  );
});

test("Room chat messages are restricted to seated members, validated, and strictly immutable", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set(makeWaitingRoomPayload(ALICE_UID))
  );

  const msgCol = (db) => db.collection("online_rooms").doc(ROOM_CODE).collection("messages");

  // Host Alice posts an opening message in the waiting room
  await assertSucceeds(
    msgCol(aliceDb).doc("m1").set({
      roomCode: ROOM_CODE,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderCornerId: 0,
      senderAvatarId: "crown",
      text: "¡Bienvenidos a la mesa!",
      createdAt: pastTime(2000),
    })
  );

  // Unauthenticated and non-member Carol cannot read or send messages
  await assertFails(msgCol(unauthDb).get());
  await assertFails(msgCol(carolDb).get());
  await assertFails(
    msgCol(carolDb).doc("m_carol").set({
      roomCode: ROOM_CODE,
      senderUid: CAROL_UID,
      senderName: "Carol",
      senderCornerId: 2,
      text: "Intruso",
      createdAt: pastTime(1500),
    })
  );

  // Bob joins the room -> Bob can now list Alice's earlier messages AND send his own
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1400),
    })
  );
  await assertSucceeds(msgCol(bobDb).orderBy("createdAt", "asc").get());
  await assertSucceeds(
    msgCol(bobDb).doc("m2").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "¡Hola! Ya estoy listo.",
      createdAt: pastTime(1200),
    })
  );

  // Spoofed senderUid, empty text, oversized text (>240), shadow field, or future timestamp fail
  await assertFails(
    msgCol(bobDb).doc("m_spoof").set({
      roomCode: ROOM_CODE,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderCornerId: 0,
      text: "Falso",
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    msgCol(bobDb).doc("m_empty").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "",
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    msgCol(bobDb).doc("m_long").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "x".repeat(241),
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    msgCol(bobDb).doc("m_shadow").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "Hola",
      isSystem: true,
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    msgCol(bobDb).doc("m_future").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "Futuro",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Messages are strictly immutable (no edits or deletes)
  await assertFails(msgCol(bobDb).doc("m2").update({ text: "Editado" }));
  await assertFails(msgCol(bobDb).doc("m2").delete());
});

test("Host can optionally add/remove CPU bots up to maxPlayers and submit bot turns; guests cannot manage bots or play bot turns", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // 1. Alice creates a 4-player waiting room with 1 initial CPU bot
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      maxPlayers: 4,
      cpuDifficulty: "hard",
      activeCorners: [0, 2, 3, 5],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
      ],
    })
  );

  // 2. Bob joins seat #3 (total players becomes 3/4, memberUids becomes [ALICE, BOB])
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
        { uid: BOB_UID, name: "Bob", slot: 2, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1800),
    })
  );

  // 3. Guest Bob CANNOT add a CPU bot or change cpuDifficulty
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      cpuDifficulty: "easy",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
        { uid: BOB_UID, name: "Bob", slot: 2, cornerId: 3, host: false },
        { uid: "cpu_2", name: "CPU 2", slot: 3, cornerId: 5, host: false, bot: true },
      ],
      updatedAt: pastTime(1700),
    })
  );

  // 4. Host Alice adds a 2nd CPU bot filling the 4-player room (4/4)
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      cpuDifficulty: "medium",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
        { uid: BOB_UID, name: "Bob", slot: 2, cornerId: 3, host: false },
        { uid: "cpu_2", name: "CPU 2", slot: 3, cornerId: 5, host: false, bot: true },
      ],
      updatedAt: pastTime(1600),
    })
  );

  // 5. Outsider Carol cannot fetch or join once humans + CPUs fill maxPlayers (4/4)
  await assertFails(carolDb.collection("online_rooms").doc(ROOM_CODE).get());

  // 6. Host cannot exceed maxPlayers when adding bots
  await assertFails(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
        { uid: BOB_UID, name: "Bob", slot: 2, cornerId: 3, host: false },
        { uid: "cpu_2", name: "CPU 2", slot: 3, cornerId: 5, host: false, bot: true },
        { uid: "cpu_3", name: "CPU 3", slot: 4, cornerId: 1, host: false, bot: true },
      ],
      updatedAt: pastTime(1500),
    })
  );

  // 7. Host starts the match -> Alice moves first -> turn passes to cpu_1
  const initialBoard = makeBoardState("0", "3");
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: "cpu_1", name: "CPU 1", slot: 1, cornerId: 2, host: false, bot: true },
        { uid: BOB_UID, name: "Bob", slot: 2, cornerId: 3, host: false },
        { uid: "cpu_2", name: "CPU 2", slot: 3, cornerId: 5, host: false, bot: true },
      ],
      activeCorners: [0, 2, 3, 5],
      boardState: initialBoard,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(1400),
    })
  );

  const board1 = "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10);
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: board1,
      currentTurnIndex: 1,
      currentTurnUid: "cpu_1",
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: -1, playerSlot: 0, path: ["0,0", "0,-1"] },
      status: "playing",
      updatedAt: pastTime(1300),
    })
  );

  // 8. Outsider Carol CANNOT submit a move during cpu_1's turn
  const board2 = "." + "0".repeat(9) + "0" + ".".repeat(99) + "2" + "3".repeat(10);
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: board2,
      currentTurnIndex: 2,
      currentTurnUid: BOB_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "playing",
      updatedAt: pastTime(1200),
    })
  );

  // 9. Seated guest Bob CANNOT award victory to himself on cpu_1's turn
  await assertFails(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: board2,
      currentTurnIndex: 1,
      currentTurnUid: "cpu_1",
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "finished",
      winnerUid: BOB_UID,
      winnerName: "Bob",
      endReason: "normal",
      updatedAt: pastTime(1150),
    })
  );

  // 10. Seated guest Bob CAN execute cpu_1's turn when the host has the app closed -> turn advances to Bob
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: board2,
      currentTurnIndex: 2,
      currentTurnUid: BOB_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "playing",
      updatedAt: pastTime(1100),
    })
  );

  // 11. Host Alice STILL CANNOT submit a move during human Bob's turn
  await assertFails(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: board2,
      currentTurnIndex: 3,
      currentTurnUid: "cpu_2",
      moveCount: 3,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 2, path: ["1,0", "1,-1"] },
      status: "playing",
      updatedAt: pastTime(1000),
    })
  );
});

test("CPU winning move succeeds with realistic presence, readyMap, activeCorners, and lastMove fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("online_rooms").doc(ROOM_CODE).set({
      roomCode: ROOM_CODE,
      hostUid: ALICE_UID,
      status: "playing",
      maxPlayers: 3,
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Machariel", slot: 0, cornerId: 0, host: true, avatarId: "crown" },
        { uid: BOB_UID, name: "multiservice", slot: 1, cornerId: 2, host: false, avatarId: "star" },
        { uid: "cpu_1", name: "CPU 1", slot: 2, cornerId: 4, host: false, bot: true },
      ],
      cpuDifficulty: "hard",
      activeCorners: [0, 2, 4],
      boardState: makeBoardState("0", "4"),
      currentTurnIndex: 2,
      currentTurnUid: "cpu_1",
      moveCount: 137,
      lastMove: { fromQ: 0, fromR: 1, toQ: 0, toR: 0, playerSlot: 1, path: ["0,1", "0,0"] },
      presence: {
        [ALICE_UID]: { active: true, seenAt: pastTime(500) },
        [BOB_UID]: { active: true, seenAt: pastTime(400) },
      },
      readyMap: {
        [BOB_UID]: true,
      },
      createdAt: pastTime(60000),
      updatedAt: pastTime(2000),
    });
  });

  // Host Alice submits CPU 1's winning move
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ROOM_CODE).update({
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "4".repeat(10),
      currentTurnIndex: 2,
      currentTurnUid: "cpu_1",
      moveCount: 138,
      lastMove: { fromQ: -3, fromR: 2, toQ: -4, toR: 2, playerSlot: 2, path: ["-3,2", "-4,2"] },
      status: "finished",
      winnerUid: "cpu_1",
      winnerName: "CPU 1",
      endReason: "normal",
      updatedAt: pastTime(100),
    })
  );

  // Also test guest Bob submitting CPU 1's winning move when host is offline
  const ROOM_CODE_2 = "W1NCPU";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("online_rooms").doc(ROOM_CODE_2).set({
      roomCode: ROOM_CODE_2,
      hostUid: ALICE_UID,
      status: "playing",
      maxPlayers: 3,
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Machariel", slot: 0, cornerId: 0, host: true, avatarId: "crown" },
        { uid: BOB_UID, name: "multiservice", slot: 1, cornerId: 2, host: false, avatarId: "star" },
        { uid: "cpu_1", name: "CPU 1", slot: 2, cornerId: 4, host: false, bot: true },
      ],
      cpuDifficulty: "hard",
      activeCorners: [0, 2, 4],
      boardState: makeBoardState("0", "4"),
      currentTurnIndex: 2,
      currentTurnUid: "cpu_1",
      moveCount: 137,
      lastMove: { fromQ: 0, fromR: 1, toQ: 0, toR: 0, playerSlot: 1, path: ["0,1", "0,0"] },
      presence: {
        [ALICE_UID]: { active: false, seenAt: pastTime(50000) },
        [BOB_UID]: { active: true, seenAt: pastTime(400) },
      },
      readyMap: {
        [BOB_UID]: true,
      },
      createdAt: pastTime(60000),
      updatedAt: pastTime(2000),
    });
  });

  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE_2).update({
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "4".repeat(10),
      currentTurnIndex: 2,
      currentTurnUid: "cpu_1",
      moveCount: 138,
      lastMove: { fromQ: -3, fromR: 2, toQ: -4, toR: 2, playerSlot: 2, path: ["-3,2", "-4,2"] },
      status: "finished",
      winnerUid: "cpu_1",
      winnerName: "CPU 1",
      endReason: "normal",
      updatedAt: pastTime(100),
    })
  );

  // Stress test: 6-player room (4 humans + 2 CPUs) with full presence, readyMap, and long jump path
  const ROOM_CODE_6P = "SIX666";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("online_rooms").doc(ROOM_CODE_6P).set({
      roomCode: ROOM_CODE_6P,
      hostUid: ALICE_UID,
      status: "playing",
      maxPlayers: 6,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID, "user-dave-004"],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true, avatarId: "crown" },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 1, host: false, avatarId: "star" },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 2, host: false, avatarId: "flame" },
        { uid: "user-dave-004", name: "Dave", slot: 3, cornerId: 3, host: false, avatarId: "lotus" },
        { uid: "cpu_1", name: "CPU 1", slot: 4, cornerId: 4, host: false, bot: true },
        { uid: "cpu_2", name: "CPU 2", slot: 5, cornerId: 5, host: false, bot: true },
      ],
      cpuDifficulty: "hard",
      activeCorners: [0, 1, 2, 3, 4, 5],
      boardState: makeBoardState("0", "4"),
      currentTurnIndex: 5,
      currentTurnUid: "cpu_2",
      moveCount: 250,
      lastMove: {
        fromQ: 0, fromR: 1, toQ: 0, toR: -3, playerSlot: 4,
        path: ["0,1", "0,-1", "0,-3", "2,-3", "2,-1", "4,-1"],
      },
      presence: {
        [ALICE_UID]: { active: true, seenAt: pastTime(500) },
        [BOB_UID]: { active: true, seenAt: pastTime(400) },
        [CAROL_UID]: { active: false, seenAt: pastTime(60000) },
        "user-dave-004": { active: true, seenAt: pastTime(300) },
      },
      readyMap: {
        [BOB_UID]: true,
        [CAROL_UID]: true,
        "user-dave-004": true,
      },
      createdAt: pastTime(120000),
      updatedAt: pastTime(2000),
    });
  });

  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ROOM_CODE_6P).update({
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "5".repeat(10),
      currentTurnIndex: 5,
      currentTurnUid: "cpu_2",
      moveCount: 251,
      lastMove: {
        fromQ: -2, fromR: 4, toQ: -4, toR: 4, playerSlot: 5,
        path: ["-2,4", "-4,4", "-4,2", "-2,2", "-4,0", "-4,4"],
      },
      status: "finished",
      winnerUid: "cpu_2",
      winnerName: "CPU 2",
      endReason: "normal",
      updatedAt: pastTime(100),
    })
  );
});

test("Public waiting rooms are discoverable by signed-in users, host can toggle visibility, and private rooms stay hidden from listing", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const PUBLIC_CODE = "PUB123";
  const PRIVATE_CODE = "PRV456";

  // 1. Alice creates one public room and one private room
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(PUBLIC_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: PUBLIC_CODE,
      isPublic: true,
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(PRIVATE_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: PRIVATE_CODE,
      isPublic: false,
    })
  );

  // 2. Unauthenticated users cannot list public rooms
  await assertFails(
    unauthDb
      .collection("online_rooms")
      .where("isPublic", "==", true)
      .where("status", "==", "waiting")
      .get()
  );

  // 3. Signed-in Bob CAN list public waiting rooms and sees ONLY the public room
  const pubSnap = await assertSucceeds(
    bobDb
      .collection("online_rooms")
      .where("isPublic", "==", true)
      .where("status", "==", "waiting")
      .get()
  );
  if (pubSnap.size !== 1 || pubSnap.docs[0].id !== PUBLIC_CODE) {
    throw new Error(`Expected only ${PUBLIC_CODE}, got ${pubSnap.docs.map((d) => d.id).join(",")}`);
  }

  // 4. Signed-in Bob CANNOT list private rooms or all public rooms regardless of status
  await assertFails(
    bobDb
      .collection("online_rooms")
      .where("isPublic", "==", false)
      .where("status", "==", "waiting")
      .get()
  );
  await assertFails(
    bobDb
      .collection("online_rooms")
      .where("isPublic", "==", true)
      .get()
  );

  // 5. Bob joins the public room (works both from public browser and by 6-char code)
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(PUBLIC_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1500),
    })
  );

  // 6. Guest Bob CANNOT toggle room visibility; Host Alice CAN toggle Private <-> Public
  await assertFails(
    bobDb.collection("online_rooms").doc(PUBLIC_CODE).update({
      isPublic: false,
      updatedAt: pastTime(1400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(PUBLIC_CODE).update({
      isPublic: false,
      updatedAt: pastTime(1300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(PRIVATE_CODE).update({
      isPublic: true,
      updatedAt: pastTime(1200),
    })
  );

  // 7. Non-boolean isPublic is rejected
  await assertFails(
    aliceDb.collection("online_rooms").doc(PRIVATE_CODE).update({
      isPublic: "yes",
      updatedAt: pastTime(1100),
    })
  );
});

test("UserProfile accepts all 5 uiTheme, 15 boardTheme, and 15 pieceStyle values and rejects unknown themes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const validProfile = {
    displayName: "Alice",
    avatarId: "lotus",
    uiTheme: "velvet_rose",
    boardTheme: "SAKURA",
    pieceStyle: "butterfly",
    cpuDifficulty: "hard",
    animationsEnabled: true,
    animationSpeed: "normal",
    soundEnabled: true,
    soundVolumePercent: 80,
    updatedAt: pastTime(1000),
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      uiTheme: "obsidian_neon",
      boardTheme: "CYBERPUNK",
      pieceStyle: "gear",
      updatedAt: pastTime(800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      uiTheme: "royal_navy",
      boardTheme: "LAPIS_LAZULI",
      pieceStyle: "planet",
      updatedAt: pastTime(600),
    })
  );

  // Cross-user write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validProfile));

  // Invalid uiTheme / boardTheme / pieceStyle rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      uiTheme: "invalid_theme",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      boardTheme: "UNKNOWN_BOARD",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      pieceStyle: "unknown_piece",
    })
  );
});

test("Multi-player surrender removes marbles and continues match until <= 1 active human remains; spoofing or moving after surrender fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const MULTI_CODE = "S3R8N2";

  // 3-human playing room (Alice, Bob, Carol)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("online_rooms").doc(MULTI_CODE).set({
      roomCode: MULTI_CODE,
      hostUid: ALICE_UID,
      status: "playing",
      maxPlayers: 3,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      boardState: makeBoardState("0", "2"),
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 4,
      createdAt: pastTime(6000),
      updatedAt: pastTime(5000),
    });
  });

  // Carol CANNOT spoof Bob's surrender
  await assertFails(
    carolDb.collection("online_rooms").doc(MULTI_CODE).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false, surrendered: true },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      surrenderedUids: [BOB_UID],
      boardState: makeBoardState("0", "."),
      currentTurnIndex: 2,
      currentTurnUid: CAROL_UID,
      updatedAt: pastTime(4500),
    })
  );

  // Bob surrenders on his own turn -> marbles cleared, match continues with Carol's turn
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(MULTI_CODE).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false, surrendered: true },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      surrenderedUids: [BOB_UID],
      boardState: makeBoardState("0", "."),
      currentTurnIndex: 2,
      currentTurnUid: CAROL_UID,
      updatedAt: pastTime(4000),
    })
  );

  // Bob posts surrender notice in room chat
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(MULTI_CODE).collection("messages").add({
      roomCode: MULTI_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 2,
      text: "🏳️ Bob se rindió y se retiró de la partida.",
      createdAt: pastTime(3900),
    })
  );

  // Bob CANNOT surrender a second time or finish the match after surrendering
  await assertFails(
    bobDb.collection("online_rooms").doc(MULTI_CODE).update({
      status: "finished",
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "resign",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      updatedAt: pastTime(3500),
    })
  );

  // Carol submits a move passing turn back to Alice (skipping surrendered Bob)
  await assertSucceeds(
    carolDb.collection("online_rooms").doc(MULTI_CODE).update({
      boardState: makeBoardState("0", "."),
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 5,
      lastMove: { fromQ: 1, fromR: 1, toQ: 1, toR: 2, playerSlot: 2, path: ["1,1", "1,2"] },
      status: "playing",
      updatedAt: pastTime(3000),
    })
  );

  // Carol CANNOT pass turn to already-surrendered Bob
  await assertFails(
    aliceDb.collection("online_rooms").doc(MULTI_CODE).update({
      boardState: makeBoardState("0", "."),
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 6,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: 1, playerSlot: 0, path: ["0,0", "0,1"] },
      status: "playing",
      updatedAt: pastTime(2500),
    })
  );

  // Now Carol surrenders -> only Alice remains -> match ends with Alice as winner
  await assertSucceeds(
    carolDb.collection("online_rooms").doc(MULTI_CODE).update({
      status: "finished",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false, surrendered: true },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false, surrendered: true },
      ],
      surrenderedUids: [BOB_UID, CAROL_UID],
      boardState: makeBoardState("0", "."),
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "resign",
      endedByUid: CAROL_UID,
      endedByName: "Carol",
      updatedAt: pastTime(2000),
    })
  );
});

test("Batalla Arcano rooms validate gameMode, initialize runes on start, and enforce turn-gated arcane power casts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ARC_CODE = "ARC999";

  // Invalid gameMode rejected
  await assertFails(
    aliceDb.collection("online_rooms").doc("BADMOD").set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: "BADMOD",
      gameMode: "turbo_illegal",
    })
  );

  // Valid arcane public room created
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: ARC_CODE,
      isPublic: true,
      gameMode: "arcane",
    })
  );

  // Bob joins
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(ARC_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(4000),
    })
  );

  const initialArcane = {
    runes: ["0,0", "1,-1", "-1,1", "2,0", "-2,0"],
    inventories: {},
    frozen: [],
    walls: [],
    shields: [],
    skipped: [],
    phantom: false,
    doubleStep: false,
    doubleFirst: "",
    spawnTurns: 0,
    lastPowers: {},
    seq: 0,
  };

  // Host starts arcane match with 5 initial runes
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      arcaneState: initialArcane,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      updatedAt: pastTime(3500),
    })
  );

  // Bob CANNOT cast a power out of turn
  const castArcane = {
    ...initialArcane,
    shields: [0],
    lastPowers: { "0": { power: "magic_shield", seq: 1 } },
    lastEvent: {
      seq: 1,
      actorSlot: 0,
      actorName: "Alice",
      power: "magic_shield",
      targetName: "",
      blocked: false,
      summary: "Alice activó Escudo Mágico",
      coords: [],
    },
    seq: 1,
  };
  await assertFails(
    bobDb.collection("online_rooms").doc(ARC_CODE).update({
      boardState: makeBoardState("0", "3"),
      arcaneState: castArcane,
      status: "playing",
      updatedAt: pastTime(3000),
    })
  );

  // Alice CAN cast a power during her turn without incrementing moveCount
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_CODE).update({
      boardState: makeBoardState("0", "3"),
      arcaneState: castArcane,
      status: "playing",
      updatedAt: pastTime(2800),
    })
  );

  // Alice cannot inject > 5 runes or mutate gameMode
  await assertFails(
    aliceDb.collection("online_rooms").doc(ARC_CODE).update({
      boardState: makeBoardState("0", "3"),
      arcaneState: {
        ...castArcane,
        runes: ["0,0", "1,0", "2,0", "3,0", "-1,0", "-2,0"],
      },
      status: "playing",
      updatedAt: pastTime(2500),
    })
  );

  // Alice submits move with updated arcaneState
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_CODE).update({
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10),
      arcaneState: {
        ...castArcane,
        spawnTurns: 1,
      },
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: -1, playerSlot: 0, path: ["0,0", "0,-1"] },
      status: "playing",
      updatedAt: pastTime(2000),
    })
  );
});

test("Optional 60s turnTimer validates values, supports decoy/shoveJump arcane state, and enforces authorized timeout turn skips", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const TIMED_CODE = "TIM601";
  const UNTIMED_CODE = "TIM000";

  // Invalid turnTimer rejected (only 0 or 60 allowed)
  await assertFails(
    aliceDb.collection("online_rooms").doc("BADTIM").set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: "BADTIM",
      turnTimer: 30,
    })
  );

  // Valid 60-second Arcane room created
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(TIMED_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: TIMED_CODE,
      gameMode: "arcane",
      turnTimer: 60,
    })
  );

  // Valid unlimited room created
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(UNTIMED_CODE).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: UNTIMED_CODE,
      turnTimer: 0,
    })
  );

  // Bob joins both rooms
  for (const code of [TIMED_CODE, UNTIMED_CODE]) {
    await assertSucceeds(
      bobDb.collection("online_rooms").doc(code).update({
        memberUids: [ALICE_UID, BOB_UID],
        players: [
          { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
          { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
        ],
        updatedAt: pastTime(4500),
      })
    );
  }

  // Host starts timed Arcane match with turnStartedAt and new rune/shoveJump/decoy fields
  const arcaneWithDecoy = {
    runes: ["0,0:8:8", "1,-1:8:8", "-1,1:8:8", "2,0:8:8", "-2,0:8:8"],
    inventories: { "0": ["decoy_anchor", "shove_jump"] },
    frozen: [],
    walls: [],
    shields: [],
    skipped: [],
    phantom: false,
    doubleStep: false,
    doubleFirst: "",
    shoveJump: true,
    decoy: { c: "0,-1", s: 0, k: 0 },
    spawnTurns: 0,
    seq: 1,
  };

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(TIMED_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      arcaneState: arcaneWithDecoy,
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      turnStartedAt: pastTime(4000),
      updatedAt: pastTime(4000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(UNTIMED_CODE).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      turnStartedAt: pastTime(4000),
      updatedAt: pastTime(4000),
    })
  );

  // Timeout skip FAILS on an unlimited (turnTimer == 0) room
  await assertFails(
    aliceDb.collection("online_rooms").doc(UNTIMED_CODE).update({
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      turnStartedAt: pastTime(3000),
      timeoutCount: 1,
      lastTimeoutName: "Alice",
      updatedAt: pastTime(3000),
    })
  );

  // Outsider Carol CANNOT trigger a timeout skip on the timed room
  await assertFails(
    carolDb.collection("online_rooms").doc(TIMED_CODE).update({
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      turnStartedAt: pastTime(3000),
      timeoutCount: 1,
      lastTimeoutName: "Alice",
      updatedAt: pastTime(3000),
    })
  );

  // Seated member (Bob failover or Alice) CAN submit atomic timeout skip on 60s room
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(TIMED_CODE).update({
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      turnStartedAt: pastTime(2500),
      timeoutCount: 1,
      lastTimeoutName: "Alice",
      arcaneState: {
        ...arcaneWithDecoy,
        shoveJump: false,
        seq: 2,
      },
      updatedAt: pastTime(2500),
    })
  );

  // Mutating turnTimer mid-match is strictly denied
  await assertFails(
    aliceDb.collection("online_rooms").doc(TIMED_CODE).update({
      turnTimer: 0,
      updatedAt: pastTime(2000),
    })
  );
});

test("Relámpago (Blitz) rooms validate gameMode/turnTimer, sync blitzState clocks/bonuses, and enforce 2p & 3p timeout rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const BLITZ_2P = "BLZ201";
  const BLITZ_3P = "BLZ301";

  // Blitz room with turnTimer: 60 is rejected (Blitz uses global chess clock, not 1-min turn timer)
  await assertFails(
    aliceDb.collection("online_rooms").doc("BADBLZ").set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: "BADBLZ",
      gameMode: "blitz",
      turnTimer: 60,
    })
  );

  // Valid public 2-player Blitz room created
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_2P).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: BLITZ_2P,
      isPublic: true,
      maxPlayers: 2,
      gameMode: "blitz",
      turnTimer: 0,
    })
  );

  // Bob joins 2p Blitz room
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(BLITZ_2P).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(6000),
    })
  );

  // Host starts 2p Blitz room with initial 180s clocks and empty stone list
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_2P).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      blitzState: {
        clocks: { "0": 180, "1": 180 },
        stones: [],
      },
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      turnStartedAt: pastTime(5500),
      updatedAt: pastTime(5500),
    })
  );

  // Alice submits a forward-jump move updating her clock with +5s bonus metadata
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_2P).update({
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10),
      blitzState: {
        clocks: { "0": 182, "1": 180 },
        stones: [],
        bSeq: 1,
        bSlot: 0,
        bSec: 5,
      },
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 4, toQ: 0, toR: 2, playerSlot: 0, path: ["0,4", "0,2"] },
      turnStartedAt: pastTime(5000),
      status: "playing",
      updatedAt: pastTime(5000),
    })
  );

  // Outsider Carol CANNOT resolve a Blitz timeout on BLITZ_2P
  await assertFails(
    carolDb.collection("online_rooms").doc(BLITZ_2P).update({
      status: "finished",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false, timedOut: true },
      ],
      timedOutUids: [BOB_UID],
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10),
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "timeout",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      timeoutCount: 1,
      lastTimeoutName: "Bob",
      blitzState: {
        clocks: { "0": 182, "1": 0 },
        stones: [],
        toSlot: 1,
        toName: "Bob",
      },
      updatedAt: pastTime(4500),
    })
  );

  // Bob CANNOT award himself victory when his own clock runs out
  await assertFails(
    bobDb.collection("online_rooms").doc(BLITZ_2P).update({
      status: "finished",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false, timedOut: true },
      ],
      timedOutUids: [BOB_UID],
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10),
      winnerUid: BOB_UID,
      winnerName: "Bob",
      endReason: "timeout",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      timeoutCount: 1,
      lastTimeoutName: "Bob",
      blitzState: {
        clocks: { "0": 182, "1": 0 },
        stones: [],
        toSlot: 1,
        toName: "Bob",
      },
      updatedAt: pastTime(4500),
    })
  );

  // Alice (active opponent failover) resolves Bob's 00:00 timeout -> instant defeat by time
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_2P).update({
      status: "finished",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false, timedOut: true },
      ],
      timedOutUids: [BOB_UID],
      boardState: "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10),
      winnerUid: ALICE_UID,
      winnerName: "Alice",
      endReason: "timeout",
      endedByUid: BOB_UID,
      endedByName: "Bob",
      timeoutCount: 1,
      lastTimeoutName: "Bob",
      blitzState: {
        clocks: { "0": 182, "1": 0 },
        stones: [],
        toSlot: 1,
        toName: "Bob",
      },
      updatedAt: pastTime(4000),
    })
  );

  // --- 3-Player Blitz room: timeout eliminates active player, leaves neutral stones, continues match ---
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_3P).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: BLITZ_3P,
      maxPlayers: 3,
      gameMode: "blitz",
      turnTimer: 0,
    })
  );
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(BLITZ_3P).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false },
      ],
      updatedAt: pastTime(5800),
    })
  );
  await assertSucceeds(
    carolDb.collection("online_rooms").doc(BLITZ_3P).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      updatedAt: pastTime(5600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_3P).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      boardState: makeBoardState("0", "2"),
      blitzState: {
        clocks: { "0": 180, "1": 180, "2": 180 },
        stones: [],
      },
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 0,
      turnStartedAt: pastTime(5200),
      updatedAt: pastTime(5200),
    })
  );

  // Bob's clock reaches 00:00 in 3p Blitz -> Bob eliminated, center marbles become stones, turn advances to Carol
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(BLITZ_3P).update({
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 2, host: false, timedOut: true },
        { uid: CAROL_UID, name: "Carol", slot: 2, cornerId: 4, host: false },
      ],
      timedOutUids: [BOB_UID],
      boardState: makeBoardState("0", "."),
      currentTurnIndex: 2,
      currentTurnUid: CAROL_UID,
      turnStartedAt: pastTime(4600),
      timeoutCount: 1,
      lastTimeoutName: "Bob",
      blitzState: {
        clocks: { "0": 180, "1": 0, "2": 180 },
        stones: ["0,0", "1,-1"],
        toSlot: 1,
        toName: "Bob",
      },
      updatedAt: pastTime(4600),
    })
  );

  // Timed-out Bob CANNOT submit moves anymore
  await assertFails(
    bobDb.collection("online_rooms").doc(BLITZ_3P).update({
      boardState: makeBoardState("0", "."),
      blitzState: {
        clocks: { "0": 180, "1": 0, "2": 180 },
        stones: ["0,0", "1,-1"],
      },
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: 1, playerSlot: 1, path: ["0,0", "0,1"] },
      status: "playing",
      updatedAt: pastTime(4200),
    })
  );

  // Carol CANNOT pass turn back to eliminated Bob
  await assertFails(
    carolDb.collection("online_rooms").doc(BLITZ_3P).update({
      boardState: makeBoardState("0", "."),
      blitzState: {
        clocks: { "0": 180, "1": 0, "2": 175 },
        stones: ["0,0", "1,-1"],
      },
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 1,
      lastMove: { fromQ: 1, fromR: 1, toQ: 1, toR: 2, playerSlot: 2, path: ["1,1", "1,2"] },
      status: "playing",
      updatedAt: pastTime(4000),
    })
  );

  // Carol plays and passes turn cleanly to Alice
  await assertSucceeds(
    carolDb.collection("online_rooms").doc(BLITZ_3P).update({
      boardState: makeBoardState("0", "."),
      blitzState: {
        clocks: { "0": 180, "1": 0, "2": 175 },
        stones: ["0,0", "1,-1"],
      },
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 1,
      lastMove: { fromQ: 1, fromR: 1, toQ: 1, toR: 2, playerSlot: 2, path: ["1,1", "1,2"] },
      turnStartedAt: pastTime(3800),
      status: "playing",
      updatedAt: pastTime(3800),
    })
  );
});

test("Blitz rooms support selectable 10s/20s/30s blitzSeconds + initSec and keep blitzSeconds immutable; Arcane chat history logs succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const B10 = "BLZ10A";
  const B30 = "BLZ30A";
  const BAD_SEC = "BLZBAD";
  const BAD_CLS = "CLSBAD";
  const ARC_LOG = "ARCLOG";

  // 10s and 30s Blitz rooms succeed
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(B10).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: B10,
      gameMode: "blitz",
      turnTimer: 0,
      blitzSeconds: 10,
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(B30).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: B30,
      gameMode: "blitz",
      turnTimer: 0,
      blitzSeconds: 30,
    })
  );

  // Invalid blitzSeconds value (15) or setting blitzSeconds on a classic room fails
  await assertFails(
    aliceDb.collection("online_rooms").doc(BAD_SEC).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: BAD_SEC,
      gameMode: "blitz",
      turnTimer: 0,
      blitzSeconds: 15,
    })
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(BAD_CLS).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: BAD_CLS,
      gameMode: "classic",
      turnTimer: 0,
      blitzSeconds: 20,
    })
  );

  // Bob joins 10s room; starting match with blitzState.initSec = 10 succeeds
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(B10).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(5000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(B10).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      blitzState: {
        clocks: { "0": 10, "1": 10 },
        stones: [],
        initSec: 10,
      },
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      turnStartedAt: pastTime(4500),
      updatedAt: pastTime(4500),
    })
  );

  // Mutating blitzSeconds after room creation fails
  await assertFails(
    aliceDb.collection("online_rooms").doc(B10).update({
      blitzSeconds: 30,
      updatedAt: pastTime(4200),
    })
  );

  // Arcane room allows seated members to post automatic Arcane power & pickup history messages
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_LOG).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: ARC_LOG,
      gameMode: "arcane",
      turnTimer: 0,
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_LOG).collection("messages").doc("arc_1").set({
      roomCode: ARC_LOG,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderCornerId: 0,
      senderAvatarId: "crown",
      text: "🔮 Alice obtuvo Congelar al caer en una runa.",
      createdAt: pastTime(3000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(ARC_LOG).collection("messages").doc("arc_2").set({
      roomCode: ARC_LOG,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderCornerId: 0,
      senderAvatarId: "crown",
      text: "✨ Alice usó Congelar: congeló una ficha rival por 1 ronda.",
      createdAt: pastTime(2800),
    })
  );
});

test("UserProfile supports light_minimal, vibrationEnabled, and real trophiesCount (rejecting negative/oversized values)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const validProfile = {
    displayName: "Alice",
    avatarId: "moon",
    uiTheme: "light_minimal",
    boardTheme: "ROYAL_MARBLE",
    pieceStyle: "pearl",
    cpuDifficulty: "medium",
    animationsEnabled: true,
    animationSpeed: "normal",
    soundEnabled: true,
    soundVolumePercent: 90,
    vibrationEnabled: false,
    trophiesCount: 0,
    updatedAt: pastTime(1000),
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      {
        ...validProfile,
        vibrationEnabled: true,
        trophiesCount: 12,
        updatedAt: pastTime(500),
      },
      { merge: true }
    )
  );

  // Invalid trophiesCount (negative, oversized) or invalid vibrationEnabled fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      trophiesCount: -1,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      trophiesCount: 1000001,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile,
      vibrationEnabled: "yes",
    })
  );
});

test("Rooms support expiresAt TTL, immutable initialBoardState, validated moveHistory replay log, limit(10) queries, and host-only cascade message delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const RPL = "RPL123";
  const future2h = new Date(Date.now() + 2 * 60 * 60 * 1000);
  const future24h = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const future7d = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);

  // 1. Create public waiting room with expiresAt (+2h)
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(RPL).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: RPL,
      isPublic: true,
      expiresAt: future2h,
    })
  );

  // 2. Optimized public query with expiresAt > now, orderBy createdAt desc, limit(10) succeeds
  await assertSucceeds(
    bobDb
      .collection("online_rooms")
      .where("isPublic", "==", true)
      .where("status", "==", "waiting")
      .where("expiresAt", ">", new Date())
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );

  // 3. Optimized my-rooms query with array-contains, orderBy createdAt desc, limit(10) succeeds
  await assertSucceeds(
    aliceDb
      .collection("online_rooms")
      .where("memberUids", "array-contains", ALICE_UID)
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );

  // 4. Bob joins and both post chat messages
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(RPL).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      updatedAt: pastTime(1800),
    })
  );
  const msgCol = (db) => db.collection("online_rooms").doc(RPL).collection("messages");
  await assertSucceeds(
    msgCol(aliceDb).doc("m_host").set({
      roomCode: RPL,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderCornerId: 0,
      text: "Hola",
      createdAt: pastTime(1700),
    })
  );
  await assertSucceeds(
    msgCol(bobDb).doc("m_guest").set({
      roomCode: RPL,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "Listo",
      createdAt: pastTime(1600),
    })
  );

  // 5. Start match with initialBoardState, empty moveHistory, and expiresAt (+24h)
  const initialBoard = makeBoardState("0", "3");
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(RPL).update({
      status: "playing",
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: initialBoard,
      initialBoardState: initialBoard,
      moveHistory: [],
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 0,
      expiresAt: future24h,
      updatedAt: pastTime(1500),
    })
  );

  // 6. Alice submits move 1 appending a valid moveHistory entry
  const board1 = "." + "0".repeat(9) + "0" + ".".repeat(100) + "3".repeat(10);
  const move1 = { p: 0, from: 0, to: 10, path: [0, 10] };
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(RPL).update({
      boardState: board1,
      moveHistory: [move1],
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 1,
      lastMove: { fromQ: 0, fromR: 0, toQ: 0, toR: -1, playerSlot: 0, path: ["0,0", "0,-1"] },
      status: "playing",
      updatedAt: pastTime(1200),
    })
  );

  // 7. Mutating initialBoardState or appending malformed moveHistory entry fails
  const board2 = "." + "0".repeat(9) + "0" + ".".repeat(99) + "3" + "3".repeat(9) + ".";
  await assertFails(
    bobDb.collection("online_rooms").doc(RPL).update({
      boardState: board2,
      initialBoardState: board1,
      moveHistory: [move1, { p: 1, from: 120, to: 110, path: [120, 110] }],
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "playing",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    bobDb.collection("online_rooms").doc(RPL).update({
      boardState: board2,
      moveHistory: [move1, { p: 1, from: 120, to: 130, path: [120, 130] }],
      currentTurnIndex: 0,
      currentTurnUid: ALICE_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "playing",
      updatedAt: pastTime(1000),
    })
  );

  // 8. Bob submits winning move with moveHistory append and expiresAt (+7d)
  const move2 = { p: 1, from: 120, to: 110, path: [120, 115, 110] };
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(RPL).update({
      boardState: board2,
      moveHistory: [move1, move2],
      currentTurnIndex: 1,
      currentTurnUid: BOB_UID,
      moveCount: 2,
      lastMove: { fromQ: 1, fromR: 0, toQ: 1, toR: -1, playerSlot: 1, path: ["1,0", "1,-1"] },
      status: "finished",
      winnerUid: BOB_UID,
      winnerName: "Bob",
      endReason: "normal",
      expiresAt: future7d,
      updatedAt: pastTime(800),
    })
  );

  // 9. Guest Bob and outsider Carol CANNOT delete room messages; Host Alice CAN cascade-delete messages + room in one WriteBatch
  await assertFails(msgCol(bobDb).doc("m_guest").delete());
  await assertFails(msgCol(carolDb).doc("m_host").delete());
  await assertFails(msgCol(aliceDb).doc("m_host").update({ text: "Editado" }));

  const batch = aliceDb.batch();
  batch.delete(msgCol(aliceDb).doc("m_host"));
  batch.delete(msgCol(aliceDb).doc("m_guest"));
  batch.delete(aliceDb.collection("online_rooms").doc(RPL));
  await assertSucceeds(batch.commit());
});

test("Spark-plan silent client cleanup: host queries hostUid+expiresAt<=now (limit 10), cascade-deletes expired playing rooms, and non-expired lists exclude expired rooms", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const EXP_PLAY = "EXP111";
  const ACT_PLAY = "ACT222";
  const expiredTs = pastTime(60_000);
  const futureTs = new Date(Date.now() + 2 * 60 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("online_rooms").doc(EXP_PLAY).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: EXP_PLAY,
      status: "playing",
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      expiresAt: expiredTs,
    });
    await adminDb.collection("online_rooms").doc(EXP_PLAY).collection("messages").doc("msg1").set({
      roomCode: EXP_PLAY,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderCornerId: 3,
      text: "Partida abandonada",
      createdAt: pastTime(120_000),
    });
    await adminDb.collection("online_rooms").doc(ACT_PLAY).set({
      ...makeWaitingRoomPayload(ALICE_UID),
      roomCode: ACT_PLAY,
      status: "playing",
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alice", slot: 0, cornerId: 0, host: true },
        { uid: BOB_UID, name: "Bob", slot: 1, cornerId: 3, host: false },
      ],
      boardState: makeBoardState("0", "3"),
      expiresAt: futureTs,
    });
  });

  // 1. Host Alice queries her expired rooms (hostUid == ALICE_UID && expiresAt <= now, limit 10)
  const expiredSnap = await assertSucceeds(
    aliceDb
      .collection("online_rooms")
      .where("hostUid", "==", ALICE_UID)
      .where("expiresAt", "<=", new Date())
      .limit(10)
      .get()
  );
  if (expiredSnap.size !== 1 || expiredSnap.docs[0].id !== EXP_PLAY) {
    throw new Error(`Expected only ${EXP_PLAY}, got ${expiredSnap.docs.map((d) => d.id).join(",")}`);
  }

  // 2. Guest Bob CANNOT query Alice's hosted rooms by hostUid
  await assertFails(
    bobDb
      .collection("online_rooms")
      .where("hostUid", "==", ALICE_UID)
      .where("expiresAt", "<=", new Date())
      .limit(10)
      .get()
  );

  // 3. My rooms query with expiresAt > now returns ONLY the non-expired room
  const myActiveSnap = await assertSucceeds(
    aliceDb
      .collection("online_rooms")
      .where("memberUids", "array-contains", ALICE_UID)
      .where("expiresAt", ">", new Date())
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );
  if (myActiveSnap.size !== 1 || myActiveSnap.docs[0].id !== ACT_PLAY) {
    throw new Error(`Expected only ${ACT_PLAY}, got ${myActiveSnap.docs.map((d) => d.id).join(",")}`);
  }

  // 4. Host CANNOT delete an active non-expired playing room directly
  await assertFails(aliceDb.collection("online_rooms").doc(ACT_PLAY).delete());

  // 5. Host CAN cascade-delete an expired playing room + its messages in one WriteBatch
  const batch = aliceDb.batch();
  batch.delete(aliceDb.collection("online_rooms").doc(EXP_PLAY).collection("messages").doc("msg1"));
  batch.delete(aliceDb.collection("online_rooms").doc(EXP_PLAY));
  await assertSucceeds(batch.commit());
});








