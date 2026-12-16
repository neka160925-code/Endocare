const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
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

test("Shared buzon_nk_050725: create, ordered list, get, and delete work without auth errors", async () => {
  const senderDb = testEnv.unauthenticatedContext().firestore();
  const karenDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    senderDb.collection("buzon_nk_050725").doc("card_1").set({
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      noteText: "Te amo Karen",
      drawingBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAA==",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Real-time ordered list query used by both devices
  await assertSucceeds(
    karenDb.collection("buzon_nk_050725").orderBy("createdAt", "desc").limit(25).get()
  );

  // Direct read works
  await assertSucceeds(karenDb.collection("buzon_nk_050725").doc("card_1").get());

  // Updates are disallowed
  await assertFails(
    karenDb.collection("buzon_nk_050725").doc("card_1").update({
      noteText: "Editado",
    })
  );

  // Delete succeeds
  await assertSucceeds(senderDb.collection("buzon_nk_050725").doc("card_1").delete());
});

test("Shared buzon_nk_050725 schema validation rejects ghost fields, wrong roomCode, empty cards, future timestamps, and other collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  // Ghost field (e.g. id) rejected
  await assertFails(
    db.collection("buzon_nk_050725").doc("bad_ghost").set({
      id: "bad_ghost",
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      noteText: "Hola",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wrong roomCode rejected
  await assertFails(
    db.collection("buzon_nk_050725").doc("bad_room").set({
      roomCode: "wrong_room",
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      noteText: "Hola",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Empty card rejected
  await assertFails(
    db.collection("buzon_nk_050725").doc("bad_empty").set({
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "cream",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    db.collection("buzon_nk_050725").doc("bad_future").set({
      roomCode: ROOM_CODE,
      senderLabel: "N ❤️",
      canvasTheme: "night",
      noteText: "Futuro",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Unrelated collections remain denied by default
  await assertFails(
    db.collection("other_collection").doc("doc_1").set({
      text: "blocked",
    })
  );
  await assertFails(db.collection("other_collection").get());
});
