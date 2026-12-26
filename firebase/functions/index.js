const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

/**
 * HTTPS backend health-check endpoint required by Prank Screen FX startup & foreground checks.
 * Verify Firebase App Check token in production deployments when enforcing strict attestation.
 */
exports.health = onRequest(
  {
    region: "us-central1",
    timeoutSeconds: 10,
    maxInstances: 20,
    cors: false
  },
  async (req, res) => {
    res.set("Cache-Control", "no-store, max-age=0");
    res.set("X-Content-Type-Options", "nosniff");

    if (req.method !== "GET" && req.method !== "HEAD") {
      res.status(405).json({ status: "error", message: "Method not allowed" });
      return;
    }

    try {
      const [maintenanceSnap, configSnap] = await Promise.all([
        db.collection("maintenance_status").doc("current").get(),
        db.collection("app_config").doc("global").get()
      ]);

      const maintenance = maintenanceSnap.exists ? maintenanceSnap.data() : {};
      const config = configSnap.exists ? configSnap.data() : {};

      res.status(200).json({
        status: "ok",
        service: "prank-screen-fx-api",
        maintenanceMode: Boolean(maintenance.maintenanceMode),
        minSupportedVersionCode: Number(config.minSupportedVersionCode || 1),
        timestamp: Date.now()
      });
    } catch (err) {
      res.status(503).json({
        status: "unavailable",
        message: "Unable to connect to backend data store"
      });
    }
  }
);
