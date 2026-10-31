import * as functions from "firebase-functions";
import * as admin from "firebase-admin";

admin.initializeApp();
const db = admin.firestore();
const messaging = admin.messaging();

/**
 * Triggered whenever a new payment request is created.
 * Dispatches a high-priority ringing push notification ONLY to the selected payer.
 */
export const onPaymentRequestCreated = functions.firestore
  .document("paymentRequests/{requestId}")
  .onCreate(async (snapshot, context) => {
    const data = snapshot.data();
    if (!data) return;

    const requestId = context.params.requestId;
    const selectedPayerUid = data.selectedPayerUid;
    const requesterName = data.requesterName || "A group member";
    const merchantName = data.merchantName || "Merchant";
    const amount = String(data.amount || 0.0);
    const purpose = data.description || "Payment Request";
    const groupId = data.groupId;

    // 1. Fetch Selected Payer's Profile and FCM Token
    const payerDoc = await db.collection("users").doc(selectedPayerUid).get();
    const fcmToken = payerDoc.data()?.fcmToken;

    if (!fcmToken) {
      console.log(`No active FCM token found for selected payer ${selectedPayerUid}`);
      return;
    }

    // 2. High-Priority FCM Alert Payload
    const message: admin.messaging.Message = {
      token: fcmToken,
      data: {
        type: "PAYMENT_REQUEST",
        requestId: requestId,
        requesterName: requesterName,
        merchantName: merchantName,
        amount: amount,
        purpose: purpose,
        groupId: groupId,
      },
      android: {
        priority: "high",
        ttl: 1800, // 30 minutes expiration
        notification: {
          channelId: "channel_payment_alerts_v2",
          title: "PAYMENT REQUEST RECEIVED",
          body: `${requesterName} requested ₹${amount} for ${merchantName}`,
          priority: "max",
          sound: "default",
          clickAction: "FLUTTER_NOTIFICATION_CLICK",
        },
      },
    };

    try {
      const response = await messaging.send(message);
      console.log(`Dispatched targeted payment alert to ${selectedPayerUid}:`, response);

      // Record audit event
      await db.collection("requestEvents").add({
        requestId: requestId,
        groupId: groupId,
        actorUid: "SYSTEM",
        actorName: "Notification Service",
        eventType: "NOTIFICATION_DISPATCHED",
        details: `Prominent ringing payment alert sent to ${data.selectedPayerName || selectedPayerUid}`,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
      });
    } catch (error) {
      console.error("Error sending FCM notification:", error);
    }
  });

/**
 * Triggered when a payment request status changes.
 * Dispatches targeted updates to the requester (Approval, Rejection, Proof Submission, Verification).
 */
export const onPaymentRequestUpdated = functions.firestore
  .document("paymentRequests/{requestId}")
  .onUpdate(async (change, context) => {
    const beforeData = change.before.data();
    const afterData = change.after.data();
    if (!beforeData || !afterData) return;

    const oldStatus = beforeData.status;
    const newStatus = afterData.status;
    if (oldStatus === newStatus) return;

    const requestId = context.params.requestId;
    const requesterUid = afterData.requesterUid;
    const payerName = afterData.selectedPayerName || "Payer";
    const amount = String(afterData.amount || 0.0);

    const requesterDoc = await db.collection("users").doc(requesterUid).get();
    const requesterToken = requesterDoc.data()?.fcmToken;
    if (!requesterToken) return;

    let notifTitle = "";
    let notifBody = "";
    let eventType = "";

    switch (newStatus) {
      case "APPROVED":
        notifTitle = "Payment Request Accepted";
        notifBody = `${payerName} has accepted your payment request and is proceeding with UPI payment.`;
        eventType = "PAYMENT_APPROVED";
        break;

      case "REJECTED":
        notifTitle = "Payment Request Rejected";
        notifBody = `${payerName} has rejected your payment request for ₹${amount}.`;
        eventType = "PAYMENT_REJECTED";
        break;

      case "PROOF_SUBMITTED":
        notifTitle = "Payment Proof Submitted!";
        notifBody = `${payerName} uploaded a payment screenshot for ₹${amount}. Tap to view and show the shopkeeper.`;
        eventType = "PROOF_SUBMITTED";
        break;

      case "VERIFIED_PAID":
        notifTitle = "Payment Confirmed & Settled";
        notifBody = `Payment of ₹${amount} for ${afterData.merchantName} has been verified and settled.`;
        eventType = "PAYMENT_VERIFIED";
        break;

      default:
        return;
    }

    try {
      await messaging.send({
        token: requesterToken,
        data: {
          type: eventType,
          requestId: requestId,
          payerName: payerName,
          amount: amount,
          status: newStatus,
        },
        android: {
          priority: "high",
          notification: {
            channelId: "channel_payment_updates_v2",
            title: notifTitle,
            body: notifBody,
          },
        },
      });
      console.log(`Dispatched status update notification to requester ${requesterUid}`);
    } catch (e) {
      console.error("Error dispatching requester notification:", e);
    }
  });

/**
 * Scheduled function to expire pending payment requests older than 30 minutes.
 */
export const expireOldRequests = functions.pubsub
  .schedule("every 10 minutes")
  .onRun(async () => {
    const now = admin.firestore.Timestamp.now();
    const expiredQuery = await db.collection("paymentRequests")
      .where("status", "==", "PENDING")
      .where("expiresAt", "<=", now)
      .get();

    const batch = db.batch();
    expiredQuery.docs.forEach((doc) => {
      batch.update(doc.ref, {
        status: "EXPIRED",
        expiredAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });

    await batch.commit();
    console.log(`Expired ${expiredQuery.size} outdated payment requests.`);
  });
