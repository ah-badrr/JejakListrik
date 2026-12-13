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

function validProfile(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    name: "Bodrex",
    email: "bodrex@jejaklistrik.id",
    powerPresetKey: "R1_1300",
    tariffPerKwh: 1444.7,
    billingMode: "PRABAYAR",
    monthlyTargetKwh: 150,
    monthlyBudgetRp: 250000,
    emissionFactor: 0.87,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDevice(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    name: "AC Kamar",
    category: "AC",
    watt: 800,
    quantity: 1,
    hoursPerDay: 8.0,
    daysPerMonth: 30,
    standbyWatt: 2.0,
    notes: "Ruang tidur",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write profiles or devices", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile()));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").set(validDevice())
  );
});

test("Authenticated owner can create and update UserProfile with CUSTOM preset, budget, and emissionFactor", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile()));
  await assertSucceeds(profileRef.get());

  await assertSucceeds(
    profileRef.update({
      name: "Bodrex Baru",
      powerPresetKey: "CUSTOM",
      tariffPerKwh: 1500.0,
      billingMode: "PASCABAYAR",
      monthlyTargetKwh: 0.0,
      monthlyBudgetRp: 300000.0,
      emissionFactor: 0.9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range emissionFactor (> 2)
  await assertFails(
    profileRef.update({
      emissionFactor: 2.5,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable createdAt update
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid tariff
  await assertFails(
    profileRef.update({
      tariffPerKwh: 0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user access to profile and devices is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile({ name: "Bob" }));
    await db.collection("users").doc(BOB_UID).collection("devices").doc("d1").set(validDevice());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ name: "Hijack", updatedAt: new Date(Date.now() - 100) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").doc("d1").delete());
});

test("Authenticated owner device CRUD with standbyWatt, daysPerMonth, notes, and restore", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const devicesCol = aliceDb.collection("users").doc(ALICE_UID).collection("devices");

  await assertSucceeds(devicesCol.get());

  // Valid create
  await assertSucceeds(devicesCol.doc("dev_1").set(validDevice({ hoursPerDay: 7.5 })));

  // Reject standbyWatt > watt
  await assertFails(devicesCol.doc("dev_bad_standby").set(validDevice({ watt: 100, standbyWatt: 150 })));

  // Reject daysPerMonth > 31
  await assertFails(devicesCol.doc("dev_bad_days").set(validDevice({ daysPerMonth: 32 })));

  // Reject non-0.5 step hoursPerDay
  await assertFails(devicesCol.doc("dev_bad_step").set(validDevice({ hoursPerDay: 7.3 })));

  // Reject out-of-range watt
  await assertFails(devicesCol.doc("dev_bad_watt").set(validDevice({ watt: 15000 })));

  // Reject @DocumentId `id` key in payload
  await assertFails(devicesCol.doc("dev_with_id").set(validDevice({ id: "dev_with_id" })));

  // Reject tampered future timestamp
  await assertFails(
    devicesCol.doc("dev_future").set(validDevice({ createdAt: new Date(Date.now() + 60000) }))
  );

  // Partial update hours only (simulation apply) succeeds
  await assertSucceeds(
    devicesCol.doc("dev_1").update({
      hoursPerDay: 6.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Full editable fields update succeeds
  await assertSucceeds(
    devicesCol.doc("dev_1").update({
      name: "AC Ruang Kerja",
      category: "AC",
      watt: 400,
      quantity: 2,
      hoursPerDay: 5.5,
      daysPerMonth: 25,
      standbyWatt: 1.5,
      notes: "Hemat siang",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Delete & restore with same ID succeeds
  await assertSucceeds(devicesCol.doc("dev_1").delete());
  await assertSucceeds(devicesCol.doc("dev_1").set(validDevice()));
});
