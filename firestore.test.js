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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    fullName: "Alice Sharma",
    email: "alice@example.com",
    dateOfBirthYear: 1986,
    gender: "FEMALE",
    bloodGroup: "O+",
    emergencyContactName: "Rohan Sharma",
    emergencyContactPhone: "555-0102",
    physicianName: "Dr. Meera Patel",
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleAssessment(uid, ts) {
  return {
    userId: uid,
    age: 54,
    sex: 1,
    chestPainType: 0,
    restingBp: 142,
    cholesterol: 248,
    fastingBloodSugarHigh: false,
    restingEcg: 1,
    maxHeartRate: 132,
    exerciseAngina: true,
    oldpeak: 1.8,
    stSlope: 1,
    riskProbability: 0.72,
    riskCategory: "HIGH",
    modelName: "Logistic Regression (Cleveland-11)",
    summaryText: "Elevated estimated cardiovascular screening risk based on entered parameters.",
    aiInsight: "",
    urgentSymptomsFlag: false,
    topFactors: ["Exercise-induced angina (+)", "ST depression 1.8 mm (+)"],
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, assessments, or vitals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("assessments").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vitals").get()
  );
});

test("Owner can create and update profile; rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice K. Sharma",
      physicianName: "Dr. Alan Grant",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(sampleProfile(BOB_UID, new Date(Date.now() + 60000)))
  );

  // Reject @DocumentId `id` field inside body
  await assertFails(
    aliceDb.collection("users").doc("alice_alt").set({
      ...sampleProfile("alice_alt", ts),
      id: "alice_alt",
    })
  );
});

test("Owner can create, list, update aiInsight, and delete assessments; rejects clinical tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const assessRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("assessments")
    .doc("assess_001");

  await assertSucceeds(assessRef.set(sampleAssessment(ALICE_UID, ts)));

  // Empty or populated subcollection list query succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Updating AI insight allowed
  await assertSucceeds(
    assessRef.update({
      aiInsight: "Discuss exercise tolerance and resting blood pressure with your physician.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering with ML risk score or createdAt rejected
  await assertFails(
    assessRef.update({
      riskProbability: 0.05,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    assessRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds clinical input rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("assess_bad")
      .set({ ...sampleAssessment(ALICE_UID, ts), age: 5 })
  );

  await assertSucceeds(assessRef.delete());
});

test("Cross-user isolation blocks Bob from reading or writing Alice's health records", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("a1")
      .set(sampleAssessment(ALICE_UID, ts));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("vitals")
      .doc("v1")
      .set({
        userId: ALICE_UID,
        systolicBp: 122,
        diastolicBp: 78,
        heartRate: 68,
        note: "Morning check",
        createdAt: ts,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assessments").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assessments").doc("a1").delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vitals").get()
  );
});

test("Owner can log and list vitals; updates are rejected to keep log entries immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const vRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("vitals")
    .doc("vital_001");

  await assertSucceeds(
    vRef.set({
      userId: ALICE_UID,
      systolicBp: 118,
      diastolicBp: 76,
      heartRate: 64,
      note: "Rested 5 minutes",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vitals")
      .orderBy("createdAt", "desc")
      .get()
  );

  await assertFails(vRef.update({ systolicBp: 100 }));
  await assertSucceeds(vRef.delete());
});
