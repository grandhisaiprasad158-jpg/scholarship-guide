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

test("Unauthenticated user cannot read or write student data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("applications").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("alerts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customScholarships").get());
});

test("Student profile CRUD enforces ownership, bounds, and immutable timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Ravi Kumar",
      dateOfBirth: "15-05-2005",
      gender: "Male",
      state: "Andhra Pradesh",
      district: "Guntur",
      category: "OBC",
      familyIncome: 180000,
      educationLevel: "Undergraduate",
      institution: "JNTU Kakinada",
      course: "B.Tech CSE",
      percentage: 84.5,
      mobile: "9876543210",
      bankName: "State Bank of India",
      ifscCode: "SBIN0001234",
      accountHolder: "Ravi Kumar",
      aadhaarLast4: "4321",
      preferredLanguage: "English",
      voiceAlertsEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Bob", updatedAt: new Date(Date.now() - 1000) }));

  // Partial update allowed when createdAt untouched
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "Vijayawada",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Applications subcollection allows Kotlin create/update and blocks @DocumentId 'id' and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").set({
      userId: ALICE_UID,
      scholarshipId: "ap_vidya_deevena",
      scholarshipTitle: "Jagananna Vidya Deevena",
      state: "Andhra Pradesh",
      awardAmount: "Full Tuition Fee",
      status: "DRAFT",
      referenceCode: "VS-2026-100001",
      applicantName: "Ravi Kumar",
      dateOfBirth: "15-05-2005",
      gender: "Male",
      district: "Guntur",
      category: "OBC",
      familyIncome: 180000,
      educationLevel: "Undergraduate",
      institution: "JNTU Kakinada",
      course: "B.Tech CSE",
      percentage: 84.5,
      mobile: "9876543210",
      bankName: "SBI",
      ifscCode: "SBIN0001234",
      accountHolder: "Ravi Kumar",
      aadhaarLast4: "4321",
      completedDocuments: ["Income Certificate", "Caste Certificate"],
      voiceAutoFilled: true,
      notes: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // List own subcollection works (even unfiltered inside userId scope)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("applications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("applications").get());

  // Partial update to SUBMITTED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").update({
      status: "SUBMITTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_2").set({
      id: "app_2",
      userId: ALICE_UID,
      scholarshipId: "ap_vidya_deevena",
      scholarshipTitle: "Test",
      state: "Andhra Pradesh",
      status: "DRAFT",
      applicantName: "Ravi",
      familyIncome: 100000,
      percentage: 80,
      completedDocuments: [],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Alerts and custom scholarships enforce ownership, schema, and read-toggle updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").set({
      userId: ALICE_UID,
      scholarshipId: "custom_1",
      title: "AP Merit STEM Fellowship",
      state: "Andhra Pradesh",
      provider: "State Higher Education",
      awardSummary: "₹35,000 / year",
      deadline: "31 Mar 2027",
      requiredDocuments: ["Income Certificate", "Bonafide Certificate"],
      applyWhere: "State ePASS Portal",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customScholarships").doc("sch_1").set({
      userId: ALICE_UID,
      title: "AP Merit STEM Fellowship",
      provider: "State Higher Education",
      state: "Andhra Pradesh",
      categoryTags: ["All", "OBC"],
      educationLevels: ["Undergraduate"],
      maxIncome: 500000,
      minPercentage: 75,
      awardAmount: "₹35,000 / year",
      deadline: "31 Mar 2027",
      applyUrl: "https://scholarships.gov.in",
      applySteps: ["Register on portal", "Upload documents"],
      requiredDocuments: ["Income Certificate", "Bonafide Certificate"],
      genderRestriction: "All",
      summary: "Support for STEM undergraduates.",
      newlyAdded: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_future").set({
      userId: ALICE_UID,
      scholarshipId: "custom_1",
      title: "Future alert",
      state: "Andhra Pradesh",
      awardSummary: "₹10,000",
      requiredDocuments: ["ID Proof"],
      read: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
