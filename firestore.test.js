const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_citizen_1";
const BOB_UID = "bob_citizen_2";
const OFFICIAL_UID = "official_admin_1";
const ADMIN_EMAIL = "dogkian111@gmail.com";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("help_requests").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("community_reports").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("emergency_alerts").where("published", "==", true).get());
  await assertFails(
    unauth.collection("help_requests").doc("req_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      category: "food",
      title: "Rice pack needed",
      description: "Need rice and canned goods for 3 days.",
      barangay: "Barangay San Isidro",
      status: "open",
      visibility: "community",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Help requests: Kotlin create/update succeed, shadow & cross-user writes fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    alice.collection("help_requests").doc("req_1").set({
      userId: ALICE_UID,
      authorName: "Alice Reyes",
      category: "food",
      title: "Food relief pack",
      description: "Family of four needs rice and drinking water after flooding.",
      barangay: "Barangay San Isidro",
      latitude: 14.5995,
      longitude: 120.9842,
      status: "open",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered community query succeeds; unfiltered list fails
  await assertSucceeds(alice.collection("help_requests").where("visibility", "==", "community").get());
  await assertSucceeds(alice.collection("help_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("help_requests").get());

  // Cross-user update fails
  await assertFails(
    bob.collection("help_requests").doc("req_1").update({
      status: "fulfilled",
      updatedAt: pastDate(1000),
    })
  );

  // Owner partial update succeeds, then terminal lock prevents non-official edits after fulfilled
  await assertSucceeds(
    alice.collection("help_requests").doc("req_1").update({
      status: "fulfilled",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("help_requests").doc("req_1").update({
      title: "Reopen",
      status: "open",
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId "id" field and future timestamp
  await assertFails(
    alice.collection("help_requests").doc("req_2").set({
      id: "req_2",
      userId: ALICE_UID,
      authorName: "Alice Reyes",
      category: "food",
      title: "Bad payload",
      description: "Includes disallowed id field",
      barangay: "Barangay San Isidro",
      status: "open",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("help_requests").doc("req_3").set({
      userId: ALICE_UID,
      authorName: "Alice Reyes",
      category: "food",
      title: "Future time",
      description: "Tampered future timestamp",
      barangay: "Barangay San Isidro",
      status: "open",
      visibility: "community",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Community reports: citizens cannot self-verify; only officials can moderate", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv
    .authenticatedContext(OFFICIAL_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const ts = pastDate(10000);

  // Citizen cannot create a pre-verified report
  await assertFails(
    alice.collection("community_reports").doc("rep_bad").set({
      userId: ALICE_UID,
      authorName: "Alice",
      category: "damaged_road",
      title: "Pothole on Main St",
      description: "Deep pothole near school crossing.",
      barangay: "Barangay San Isidro",
      latitude: 14.6,
      longitude: 120.98,
      verificationStatus: "verified",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Citizen can create pending report
  await assertSucceeds(
    alice.collection("community_reports").doc("rep_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      category: "blocked_drainage",
      title: "Clogged canal on Mabini",
      description: "Storm drain is blocked with debris and flooding sidewalk.",
      barangay: "Barangay San Isidro",
      latitude: 14.601,
      longitude: 120.985,
      verificationStatus: "pending",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Citizen cannot self-verify
  await assertFails(
    alice.collection("community_reports").doc("rep_1").update({
      verificationStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );

  // Unverified email spoof cannot verify
  await assertFails(
    spoofedAdmin.collection("community_reports").doc("rep_1").update({
      verificationStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );

  // Verified admin official can verify and mark resolved
  await assertSucceeds(
    admin.collection("community_reports").doc("rep_1").update({
      verificationStatus: "verified",
      moderationNote: "Inspected by Barangay Engineering team.",
      moderatedBy: OFFICIAL_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    admin.collection("community_reports").where("verificationStatus", "==", "verified").get()
  );
});

test("Emergency alerts & service centers: officials only for writes; published/active filter for list", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv
    .authenticatedContext(OFFICIAL_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate(8000);

  await assertFails(
    alice.collection("emergency_alerts").doc("alert_1").set({
      createdBy: ALICE_UID,
      alertType: "flood",
      severity: "critical",
      title: "Fake flood warning",
      message: "Citizens must not create official alerts",
      affectedArea: "Zone 1",
      safetyTip: "None",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("emergency_alerts").doc("alert_1").set({
      createdBy: OFFICIAL_UID,
      alertType: "flood",
      severity: "warning",
      title: "Creek Water Level Rising",
      message: "San Isidro Creek reached yellow warning level. Prepare go-bags.",
      affectedArea: "Purok 2 & 3",
      safetyTip: "Move appliances to higher ground and monitor barangay advisories.",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(alice.collection("emergency_alerts").where("published", "==", true).get());
  await assertFails(alice.collection("emergency_alerts").get());
});

test("PII protection, Lost & Found secure messages, donations, and volunteer join", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv
    .authenticatedContext(OFFICIAL_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate(8000);

  // Private PII strictly owner-only
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      phone: "+639171234567",
      email: "alice@example.com",
      streetAddress: "12 Rizal St",
      maskContact: true,
      updatedAt: ts,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(admin.collection("users").doc(ALICE_UID).collection("private").doc("info").get());

  // User profile prevents self-escalating to official
  await assertFails(
    alice.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      barangay: "Barangay San Isidro",
      role: "official",
      volunteerPublic: true,
      volunteerStatus: "active",
      skills: ["First Aid"],
      availability: "Weekends",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      barangay: "Barangay San Isidro",
      role: "volunteer",
      volunteerPublic: true,
      volunteerStatus: "active",
      skills: ["First Aid", "Relief Packing"],
      availability: "Weekends",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("user_profiles").where("volunteerPublic", "==", true).get()
  );

  // Lost & Found + Secure Message requires existing itemId
  await assertSucceeds(
    alice.collection("lost_found_items").doc("lf_1").set({
      userId: ALICE_UID,
      posterName: "Alice",
      itemType: "lost",
      title: "Blue Student ID & Wallet",
      description: "Lost near Barangay Covered Court around 4 PM.",
      category: "ID & Documents",
      locationName: "Barangay Covered Court",
      status: "active",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bob.collection("secure_messages").doc("msg_bad").set({
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      itemId: "nonexistent_item",
      itemTitle: "Missing",
      message: "Found your wallet",
      read: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("secure_messages").doc("msg_1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      itemId: "lf_1",
      itemTitle: "Blue Student ID & Wallet",
      message: "I left it with the Barangay Tanod desk for safekeeping.",
      read: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("secure_messages").where("recipientId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    alice.collection("secure_messages").doc("msg_1").update({ read: true })
  );

  // Volunteer opportunity join/leave by citizen
  await assertSucceeds(
    admin.collection("volunteer_opportunities").doc("opp_1").set({
      createdBy: OFFICIAL_UID,
      title: "Drainage Cleanup Drive",
      description: "Saturday morning declogging along Mabini Creek.",
      barangay: "Barangay San Isidro",
      scheduleText: "Sat, 7:00 AM - 11:00 AM",
      skillsNeeded: "General Labor, Logistics",
      slotsNeeded: 20,
      joinedUids: [],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("volunteer_opportunities").doc("opp_1").update({
      joinedUids: [ALICE_UID],
      updatedAt: pastDate(500),
    })
  );
  // Cannot spoof another UID into joinedUids
  await assertFails(
    alice.collection("volunteer_opportunities").doc("opp_1").update({
      joinedUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(400),
    })
  );

  // Notifications subcollection
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      title: "Request Posted",
      body: "Your help request is now visible to nearby volunteers.",
      category: "request",
      read: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
});
