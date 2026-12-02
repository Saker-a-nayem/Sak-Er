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

test("Unauthenticated user cannot read or write any user data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      title: "Hack",
      description: "",
      priority: "HIGH",
      category: "Work",
      dueDate: "2026-12-01",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice collections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      title: "Alice Task",
      description: "Private",
      priority: "HIGH",
      category: "Personal",
      dueDate: "2026-12-02",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, partial update, and ghost/timestamp protections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "রহিম উদ্দিন",
      language: "bn",
      voiceName: "Kore",
      autoSpeak: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      language: "ar",
      autoSpeak: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Tasks, Reminders, Calendar, Notes, Projects CRUD and strict validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Task create & partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_1").set({
      title: "মার্কেট রিসার্চ শেষ করা",
      description: "বাংলাদেশ এআই মার্কেট",
      priority: "HIGH",
      category: "Business",
      dueDate: "2026-12-01",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject @DocumentId 'id' inside payload
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_2").set({
      id: "t_2",
      title: "Bad",
      description: "",
      priority: "LOW",
      category: "Work",
      dueDate: "",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reminder create & toggle
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("reminders").doc("r_1").set({
      title: "টিম মিটিং",
      timeLabel: "10:30 AM",
      triggerAtMillis: 1796136784000,
      recurrence: "DAILY",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Calendar event
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("calendarEvents").doc("e_1").set({
      title: "প্রজেক্ট লঞ্চ",
      notes: "জার্ভিস বাংলা অ্যাপ",
      dateIso: "2026-12-01",
      timeLabel: "15:00",
      category: "Launch",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Note with AI summary
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("n_1").set({
      title: "নতুন আইডিয়া",
      content: "ভয়েস অ্যাসিস্ট্যান্ট সিস্টেম",
      tag: "IDEA",
      pinned: true,
      aiSummary: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Project with bounded milestones
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("p_1").set({
      name: "JARVIS বাংলা Core",
      description: "Android AI upgrade",
      status: "ACTIVE",
      progress: 65,
      deadline: "2026-12-30",
      milestones: ["UI HUD", "Gemini TTS"],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("p_1").update({
      progress: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Research, Automations, Runs, Memories, Activities, and ChatMessages rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("researchReports").doc("rep_1").set({
      topic: "Bangladesh FinTech AI",
      summary: "Strong growth in mobile payments and voice AI.",
      opportunities: ["Bengali voice banking"],
      risks: ["Latency in rural areas"],
      nextSteps: ["Prototype Bengali TTS"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("automations").doc("auto_1").set({
      name: "সকালের ব্রিফিং",
      description: "Generate daily AI briefing",
      triggerType: "MORNING_BRIEFING",
      actionType: "AI_BRIEFING",
      promptTemplate: "Summarize today's tasks and reminders in Bengali.",
      enabled: true,
      lastStatus: "IDLE",
      lastOutput: "",
      runCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("automationRuns").doc("run_1").set({
      automationId: "auto_1",
      automationName: "সকালের ব্রিফিং",
      triggerType: "MANUAL",
      actionType: "AI_BRIEFING",
      status: "SUCCESS",
      output: "আজ আপনার ৩টি গুরুত্বপূর্ণ কাজ রয়েছে।",
      createdAt: created,
    })
  );
  // Immutable log cannot be updated
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("automationRuns").doc("run_1").update({
      status: "FAILED",
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      content: "User prefers concise Bengali answers.",
      category: "PREFERENCE",
      importance: 5,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").set({
      module: "CHAT",
      title: "AI query executed",
      detail: "Asked for morning briefing",
      status: "SUCCESS",
      createdAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      role: "assistant",
      text: "স্বাগতম স্যার! আমি জার্ভিস বাংলা।",
      language: "bn",
      createdAt: created,
    })
  );
});

test("Batch initialization of starter tasks and reminders collections succeeds for owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const batch = alice.batch();
  batch.set(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("starter_task_briefing"),
    {
      title: "J.A.R.V.I.S প্রতিদিনের ব্রিফিং দেখুন",
      description: "আপনার সব ডিভাইসে রিয়েল-টাইম Firestore সিঙ্ক সক্রিয় হয়েছে।",
      priority: "HIGH",
      category: "সিস্টেম",
      dueDate: "2026-12-01",
      completed: false,
      createdAt: created,
      updatedAt: created,
    }
  );
  batch.set(
    alice.collection("users").doc(ALICE_UID).collection("reminders").doc("starter_reminder_daily_sync"),
    {
      title: "সন্ধ্যার কাজ ও প্রজেক্ট চেক-ইন",
      timeLabel: "08:00 PM",
      triggerAtMillis: 1796136784000,
      recurrence: "DAILY",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    }
  );
  await assertSucceeds(batch.commit());
});

test("Tasks ordered retrieval, completion filter, and field constraints match Kotlin repository", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_open").set({
      title: "Open Task",
      description: "First",
      priority: "HIGH",
      category: "Work",
      dueDate: "2026-12-05",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ordered list query matching observeTasks / getTasks
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );

  // Filtered query matching observeTasksByCompletion
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks")
      .where("completed", "==", false)
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );

  // Reject invalid priority
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_bad_prio").set({
      title: "Bad Priority",
      description: "",
      priority: "URGENT",
      category: "Work",
      dueDate: "",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject blank title
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_blank_title").set({
      title: "",
      description: "",
      priority: "MEDIUM",
      category: "Work",
      dueDate: "",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("t_open").update({
      title: "Tampered",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});


