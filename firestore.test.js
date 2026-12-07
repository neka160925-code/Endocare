const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const N_UID = "user_n_123";
const K_UID = "user_k_456";
const ROOM_CODE = "nk_050725";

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

test("Unauthenticated user: cannot read or write buzon_nk_050725", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("buzon_nk_050725").where("roomCode", "==", ROOM_CODE).get()
  );
  await assertFails(
    unauthDb.collection("buzon_nk_050725").doc("card_1").set({
      authorUid: N_UID,
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      noteText: "Hola mi amor",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated couple (N and K): valid Kotlin create, filtered list, partial update, and delete", async () => {
  const nDb = testEnv.authenticatedContext(N_UID).firestore();
  const kDb = testEnv.authenticatedContext(K_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // N creates a card with drawingBase64 + noteText (no @DocumentId `id` field)
  await assertSucceeds(
    nDb.collection("buzon_nk_050725").doc("card_n_1").set({
      authorUid: N_UID,
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      noteText: "Siempre contigo, Karen",
      drawingBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
      createdAt: created,
      updatedAt: created,
    })
  );

  // K reads the card via filtered roomCode query and direct get
  await assertSucceeds(
    kDb.collection("buzon_nk_050725").where("roomCode", "==", ROOM_CODE).get()
  );
  await assertSucceeds(kDb.collection("buzon_nk_050725").doc("card_n_1").get());

  // Unfiltered list query without roomCode filter must fail
  await assertFails(kDb.collection("buzon_nk_050725").get());

  // N updates only noteText + updatedAt (createdAt & authorUid preserved)
  await assertSucceeds(
    nDb.collection("buzon_nk_050725").doc("card_n_1").update({
      noteText: "Siempre contigo, Karen 💜",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // K cannot edit or delete N's card
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("card_n_1").update({
      noteText: "Alterado",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(kDb.collection("buzon_nk_050725").doc("card_n_1").delete());

  // K can create and delete her own card
  await assertSucceeds(
    kDb.collection("buzon_nk_050725").doc("card_k_1").set({
      authorUid: K_UID,
      roomCode: ROOM_CODE,
      senderLabel: "Karen 💜",
      canvasTheme: "night",
      noteText: "Te amo N",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(kDb.collection("buzon_nk_050725").doc("card_k_1").delete());
});

test("Security bounds: reject spoofing, ghost fields, empty content, wrong roomCode, or future timestamps", async () => {
  const kDb = testEnv.authenticatedContext(K_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Spoofed authorUid
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("bad_spoof").set({
      authorUid: N_UID,
      roomCode: ROOM_CODE,
      senderLabel: "Karen",
      canvasTheme: "cream",
      noteText: "Test",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unexpected @DocumentId `id` or ghost field
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("bad_ghost").set({
      id: "bad_ghost",
      authorUid: K_UID,
      roomCode: ROOM_CODE,
      senderLabel: "Karen",
      canvasTheme: "cream",
      noteText: "Test",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Empty card with no note, drawing, or photo
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("bad_empty").set({
      authorUid: K_UID,
      roomCode: ROOM_CODE,
      senderLabel: "Karen",
      canvasTheme: "cream",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wrong roomCode
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("bad_room").set({
      authorUid: K_UID,
      roomCode: "other_room",
      senderLabel: "Karen",
      canvasTheme: "cream",
      noteText: "Hola",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    kDb.collection("buzon_nk_050725").doc("bad_future").set({
      authorUid: K_UID,
      roomCode: ROOM_CODE,
      senderLabel: "Karen",
      canvasTheme: "cream",
      noteText: "Futuro",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
