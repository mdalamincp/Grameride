const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DRIVER_UID = "driver_alamin_1";
const PASSENGER_UID = "passenger_karim_2";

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

test("Unauthenticated user: cannot read or write drivers, callLogs, or favorites", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("drivers").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("drivers").doc("drv_1").set({
      ownerUid: DRIVER_UID,
      driverName: "Rahim Mia",
      standPhone: "01711000000",
      vehicleType: "CNG",
      standName: "Bazar Mor",
      seatCount: 3,
      availability: "AVAILABLE",
      published: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(PASSENGER_UID).collection("callLogs").get());
  await assertFails(unauthDb.collection("users").doc(PASSENGER_UID).collection("favorites").get());
});

test("Driver listing: owner create, partial availability update, and profile edit succeed", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_cng_1").set({
      ownerUid: DRIVER_UID,
      driverName: "Abdul Karim",
      standPhone: "01712345678",
      vehicleType: "CNG",
      standName: "Station Bazar",
      vehicleLabel: "Noakhali-Th 11-2233",
      seatCount: 3,
      fareNote: "BDT 20/km",
      routeNote: "Bazar to Highway",
      availability: "AVAILABLE",
      published: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update: availability toggle
  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_cng_1").update({
      availability: "ON_TRIP",
      published: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: profile edit
  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_cng_1").update({
      driverName: "Abdul Karim Mia",
      standName: "College Gate Stand",
      seatCount: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Driver listing: rejects ghost fields, id field, future timestamps, and invalid phone/vehicle", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const nowPast = new Date(Date.now() - 2000);

  // Ghost field `isVerified`
  await assertFails(
    driverDb.collection("drivers").doc("drv_bad_1").set({
      ownerUid: DRIVER_UID,
      driverName: "Jamal Uddin",
      standPhone: "01712345678",
      vehicleType: "RICKSHAW",
      standName: "School Mor",
      seatCount: 2,
      availability: "AVAILABLE",
      published: true,
      isVerified: true,
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );

  // Forbidden `@DocumentId` `id` field in map
  await assertFails(
    driverDb.collection("drivers").doc("drv_bad_2").set({
      id: "drv_bad_2",
      ownerUid: DRIVER_UID,
      driverName: "Jamal Uddin",
      standPhone: "01712345678",
      vehicleType: "RICKSHAW",
      standName: "School Mor",
      seatCount: 2,
      availability: "AVAILABLE",
      published: true,
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );

  // Future timestamp rejected
  await assertFails(
    driverDb.collection("drivers").doc("drv_bad_3").set({
      ownerUid: DRIVER_UID,
      driverName: "Jamal Uddin",
      standPhone: "01712345678",
      vehicleType: "PRIVATE_CAR",
      standName: "Union Parishad",
      seatCount: 4,
      availability: "AVAILABLE",
      published: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: nowPast,
    })
  );

  // Invalid vehicleType rejected
  await assertFails(
    driverDb.collection("drivers").doc("drv_bad_4").set({
      ownerUid: DRIVER_UID,
      driverName: "Jamal Uddin",
      standPhone: "01712345678",
      vehicleType: "BUS",
      standName: "Union Parishad",
      seatCount: 4,
      availability: "AVAILABLE",
      published: true,
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );
});

test("Driver directory queries: published query succeeds, unfiltered query fails, cross-user write fails", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_pub").set({
      ownerUid: DRIVER_UID,
      driverName: "Selim Mia",
      standPhone: "01812345678",
      vehicleType: "RICKSHAW",
      standName: "Mosjid Mor",
      seatCount: 2,
      availability: "AVAILABLE",
      published: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_priv").set({
      ownerUid: DRIVER_UID,
      driverName: "Hidden Draft",
      standPhone: "01812345679",
      vehicleType: "PRIVATE_CAR",
      standName: "Home Stand",
      seatCount: 4,
      availability: "OFFLINE",
      published: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Passenger filtered query succeeds
  await assertSucceeds(
    passengerDb.collection("drivers").where("published", "==", true).get()
  );

  // Driver own garage query succeeds
  await assertSucceeds(
    driverDb.collection("drivers").where("ownerUid", "==", DRIVER_UID).get()
  );

  // Unfiltered drivers query rejected
  await assertFails(passengerDb.collection("drivers").get());

  // Passenger cannot read unpublished draft or modify/delete driver listing
  await assertFails(passengerDb.collection("drivers").doc("drv_priv").get());
  await assertFails(
    passengerDb.collection("drivers").doc("drv_pub").update({
      availability: "OFFLINE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(passengerDb.collection("drivers").doc("drv_pub").delete());
});

test("User-scoped callLogs & favorites: owner CRUD succeeds, cross-user access fails", async () => {
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    passengerDb
      .collection("users")
      .doc(PASSENGER_UID)
      .collection("callLogs")
      .doc("call_1")
      .set({
        userId: PASSENGER_UID,
        driverId: "drv_pub",
        driverName: "Selim Mia",
        standPhone: "01812345678",
        vehicleType: "RICKSHAW",
        standName: "Mosjid Mor",
        pickupNote: "Near primary school",
        createdAt: created,
      })
  );

  await assertSucceeds(
    passengerDb
      .collection("users")
      .doc(PASSENGER_UID)
      .collection("favorites")
      .doc("drv_pub")
      .set({
        userId: PASSENGER_UID,
        driverName: "Selim Mia",
        standPhone: "01812345678",
        vehicleType: "RICKSHAW",
        standName: "Mosjid Mor",
        createdAt: created,
      })
  );

  await assertSucceeds(
    passengerDb.collection("users").doc(PASSENGER_UID).collection("callLogs").get()
  );
  await assertSucceeds(
    passengerDb.collection("users").doc(PASSENGER_UID).collection("favorites").get()
  );

  // Cross-user isolation
  await assertFails(
    driverDb.collection("users").doc(PASSENGER_UID).collection("callLogs").get()
  );
  await assertFails(
    driverDb.collection("users").doc(PASSENGER_UID).collection("favorites").get()
  );
  await assertFails(
    driverDb
      .collection("users")
      .doc(PASSENGER_UID)
      .collection("callLogs")
      .doc("call_1")
      .delete()
  );
});
