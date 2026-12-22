const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_fulton_123";
const BOB_UID = "bob_fulton_456";
const CHARLIE_UID = "charlie_fulton_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any community data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("community_profiles").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("forum_posts").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("community_events").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("charity_projects").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("conversations").where("roomType", "==", "community").get());
});

test("Community profile enforces non-PII ownership and allows community listing", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("community_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      visibility: "community",
      displayName: "Amina Rahman",
      communityRole: "Organizer",
      area: "Fulton Downtown",
      profession: "Nurse Practitioner",
      bio: "Welcoming new Muslim families and students in Callaway County.",
      interests: ["Family Events", "Charity"],
      acceptingDms: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra PII field or @DocumentId 'id'
  await assertFails(
    alice.collection("community_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      visibility: "community",
      displayName: "Amina Rahman",
      communityRole: "Organizer",
      area: "Fulton",
      profession: "Nurse",
      bio: "Hello",
      interests: [],
      acceptingDms: true,
      email: "leak@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read community profiles with aligned query, cannot edit Alice's
  await assertSucceeds(bob.collection("community_profiles").where("visibility", "==", "community").get());
  await assertFails(bob.collection("community_profiles").get());
  await assertFails(
    bob.collection("community_profiles").doc(ALICE_UID).update({
      displayName: "Tampered",
      updatedAt: pastDate(1000),
    })
  );

  // Alice can partially update her profile without changing createdAt
  await assertSucceeds(
    alice.collection("community_profiles").doc(ALICE_UID).update({
      bio: "Updated bio for Fulton community.",
      updatedAt: pastDate(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("community_profiles").doc(ALICE_UID).update({
      bio: "Future bio",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Private settings are strictly isolated to owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      email: "amina@example.org",
      phone: "573-555-0101",
      notifyPrayers: true,
      notifyEvents: true,
      prayerMethod: "ISNA",
      asrHanafi: false,
      leadMinutes: 10,
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("private").doc("settings").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("private").get()
  );
});

test("Community chat room and 1:1 DM isolation with denormalized messages", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t = pastDate(5000);

  // Community room
  await assertSucceeds(
    alice.collection("conversations").doc("room_general").set({
      title: "Fulton General",
      roomType: "community",
      description: "Daily salaams and announcements",
      memberUids: [],
      memberNames: [],
      creatorId: ALICE_UID,
      lastMessageText: "Assalamu Alaikum Fulton!",
      lastSenderId: ALICE_UID,
      lastSenderName: "Amina Rahman",
      lastMessageAt: t,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Anyone signed in can list community rooms and send a message
  await assertSucceeds(bob.collection("conversations").where("roomType", "==", "community").get());
  await assertSucceeds(
    bob.collection("conversations").doc("room_general").collection("messages").doc("msg_1").set({
      conversationId: "room_general",
      roomType: "community",
      memberUids: [],
      senderId: BOB_UID,
      senderName: "Bilal Yusuf",
      text: "Wa alaikum assalam!",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    charlie.collection("conversations").doc("room_general").collection("messages").where("roomType", "==", "community").get()
  );

  // Direct message thread between Alice & Bob
  const dmId = `dm_${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    alice.collection("conversations").doc(dmId).set({
      title: "Direct Chat",
      roomType: "direct",
      description: "",
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Amina Rahman", "Bilal Yusuf"],
      creatorId: ALICE_UID,
      lastMessageText: "Salaam Bilal",
      lastSenderId: ALICE_UID,
      lastSenderName: "Amina Rahman",
      lastMessageAt: t,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    alice.collection("conversations").doc(dmId).collection("messages").doc("dm_msg_1").set({
      conversationId: dmId,
      roomType: "direct",
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Amina Rahman",
      text: "See you at Jumuah!",
      createdAt: pastDate(1000),
    })
  );

  // Charlie cannot read DM room, direct message doc, unfiltered messages, or spoof Alice's UID
  await assertFails(charlie.collection("conversations").doc(dmId).get());
  await assertFails(
    charlie.collection("conversations").doc(dmId).collection("messages").doc("dm_msg_1").get()
  );
  await assertFails(
    charlie.collection("conversations").doc(dmId).collection("messages").get()
  );
  await assertFails(
    charlie.collection("conversations").doc(dmId).collection("messages").where("roomType", "==", "direct").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bob.collection("conversations").doc(dmId).collection("messages").where("roomType", "==", "direct").where("memberUids", "array-contains", BOB_UID).get()
  );
});

test("Forum posts enforce atomic likes and valid replies", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastDate(5000);

  await assertSucceeds(
    alice.collection("forum_posts").doc("post_1").set({
      visibility: "community",
      authorId: ALICE_UID,
      authorName: "Amina Rahman",
      authorRole: "Organizer",
      category: "Q&A",
      title: "Jumuah carpool from Westminster College?",
      body: "Anyone heading to ICCM in Columbia this Friday at 12:30 PM?",
      likeCount: 0,
      replyCount: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Reject incrementing likeCount without atomic like doc
  await assertFails(
    bob.collection("forum_posts").doc("post_1").update({
      likeCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Atomic batch: create like marker + increment likeCount
  const batch = bob.batch();
  batch.set(bob.collection("forum_posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: pastDate(1000),
  });
  batch.update(bob.collection("forum_posts").doc("post_1"), {
    likeCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Valid reply
  await assertSucceeds(
    bob.collection("forum_posts").doc("post_1").collection("replies").doc("rep_1").set({
      postId: "post_1",
      visibility: "community",
      authorId: BOB_UID,
      authorName: "Bilal Yusuf",
      authorRole: "Student",
      body: "I have three open seats leaving from Hunter Hall!",
      createdAt: pastDate(900),
    })
  );
  await assertSucceeds(
    alice.collection("forum_posts").doc("post_1").collection("replies").where("visibility", "==", "community").get()
  );
});

test("Events RSVP, directory places, and charity pledges work securely", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastDate(5000);

  // Community event
  await assertSucceeds(
    alice.collection("community_events").doc("event_1").set({
      visibility: "community",
      creatorId: ALICE_UID,
      creatorName: "Amina Rahman",
      title: "Fulton Community Chai & Halaqah",
      category: "Halaqah",
      location: "Callaway County Public Library Room B",
      eventDateText: "Sat, Dec 26",
      eventTimeText: "5:30 PM",
      eventEpochMillis: Date.now() + 86400000 * 4,
      description: "Weekly reflection and networking over tea.",
      rsvpCount: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Atomic RSVP
  const rsvpBatch = bob.batch();
  rsvpBatch.set(bob.collection("community_events").doc("event_1").collection("rsvps").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bilal Yusuf",
    createdAt: pastDate(1000),
  });
  rsvpBatch.update(bob.collection("community_events").doc("event_1"), {
    rsvpCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(rsvpBatch.commit());

  // Charity project + pledge
  await assertSucceeds(
    alice.collection("charity_projects").doc("proj_1").set({
      visibility: "community",
      creatorId: ALICE_UID,
      title: "Fulton Winter Food Pantry Boxes",
      organizer: "Fulton Ummah Relief",
      category: "Food Relief",
      summary: "Providing halal groceries and essentials to local families.",
      goalCents: 250000,
      pledgedCents: 0,
      pledgeCount: 0,
      contactPhone: "(573) 875-4633",
      contactEmail: "relief@example.org",
      officialUrl: "https://theiccm.org",
      status: "active",
      createdAt: t,
      updatedAt: t,
    })
  );

  const pledgeBatch = bob.batch();
  pledgeBatch.set(bob.collection("users").doc(BOB_UID).collection("pledges").doc("pl_1"), {
    userId: BOB_UID,
    projectId: "proj_1",
    projectTitle: "Fulton Winter Food Pantry Boxes",
    amountCents: 5000,
    note: "May Allah accept this!",
    anonymous: false,
    createdAt: pastDate(1000),
  });
  pledgeBatch.update(bob.collection("charity_projects").doc("proj_1"), {
    pledgedCents: 5000,
    pledgeCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(pledgeBatch.commit());

  // Alice cannot read Bob's private pledge history
  await assertFails(alice.collection("users").doc(BOB_UID).collection("pledges").get());
  await assertSucceeds(bob.collection("users").doc(BOB_UID).collection("pledges").get());
});
