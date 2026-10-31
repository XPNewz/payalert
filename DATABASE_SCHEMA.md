# PayAlert Database Schema & Architecture

## Overview
PayAlert uses Cloud Firestore as its primary real-time database and Firebase Storage for verified payment proof artifacts. The system is designed around a multi-user group ledger where only authorized members can participate, and payment alerts are dispatched strictly to the assigned payer.

---

## 1. Collections & Data Models

### 1.1 `users`
Represents an authenticated user profile and registered push notification tokens.

| Field | Type | Description |
|---|---|---|
| `uid` | String (Doc ID) | Unique Firebase Auth User ID |
| `displayName` | String | User's full or recognizable display name |
| `email` | String | User's registered email address |
| `fcmToken` | String? | Current active Firebase Cloud Messaging device token |
| `notificationPreferences` | Map | Sound, vibration, and high-priority alert preferences |
| `createdAt` | Timestamp | Account creation timestamp (server-generated) |

---

### 1.2 `groups`
Shared payment coordination groups (e.g. family, roommates, trips).

| Field | Type | Description |
|---|---|---|
| `groupId` | String (Doc ID) | Unique group identifier |
| `groupName` | String | Human-readable name of the group |
| `createdBy` | String | User UID of the group creator |
| `memberUids` | Array<String> | List of UIDs of all authorized members |
| `createdAt` | Timestamp | Group creation timestamp (server-generated) |

---

### 1.3 `groupInvitations`
Short 6-character cryptographically random codes used to invite new members to a group.

| Field | Type | Description |
|---|---|---|
| `invitationId` | String (Doc ID) | Unique invitation record ID |
| `groupId` | String | Target group ID |
| `groupName` | String | Name of group (denormalized for preview) |
| `code` | String | 6-character uppercase alphanumeric code (e.g., `7X8K2M`) |
| `createdBy` | String | UID of member who generated the invite |
| `status` | String | `ACTIVE`, `EXPIRED`, or `REVOKED` |
| `expiresAt` | Timestamp | Expiration timestamp (default 7 days) |
| `usedBy` | Array<String> | UIDs of users who joined with this code |
| `createdAt` | Timestamp | Timestamp when code was issued |

---

### 1.4 `paymentRequests`
The core payment coordination entity representing a merchant payment request.

| Field | Type | Description |
|---|---|---|
| `requestId` | String (Doc ID) | Unique request ID |
| `groupId` | String | Target group ID |
| `groupName` | String | Group name |
| `requesterUid` | String | UID of the member who created the request |
| `requesterName` | String | Display name of the requester |
| `selectedPayerUid` | String | UID of the member selected to pay |
| `selectedPayerName` | String | Display name of the selected payer |
| `merchantName` | String | Merchant / Shopkeeper name extracted or entered |
| `merchantUpiId` | String | Validated UPI VPA (e.g. `shop@upi`) |
| `amount` | Number | Exact requested amount in INR (> 0) |
| `currency` | String | Currency code (default `INR`) |
| `description` | String | Purpose/item description (e.g. `Stationery`) |
| `transactionRef` | String | Optional invoice or order reference |
| `paymentUri` | String | Validated `upi://pay` URI with pre-filled amount |
| `status` | String | Current state machine status (see Section 2) |
| `proofId` | String? | Associated PaymentProof document ID |
| `proofImageUrl` | String? | Firebase Storage download URL for receipt image |
| `verifiedByUid` | String? | UID of requester who verified payment with merchant |
| `verifiedByName` | String? | Name of verifying user |
| `createdAt` | Timestamp | Server-generated creation timestamp |
| `expiresAt` | Timestamp | Expiration timestamp (default 30 minutes) |
| `approvedAt` | Timestamp? | Timestamp when payer accepted responsibility |
| `rejectedAt` | Timestamp? | Timestamp when payer rejected the request |
| `proofSubmittedAt`| Timestamp? | Timestamp when proof screenshot was uploaded |
| `verifiedAt` | Timestamp? | Timestamp when payment was confirmed as paid |

---

### 1.5 `paymentProofs`
Immutable record of payment proof submitted by the payer.

| Field | Type | Description |
|---|---|---|
| `proofId` | String (Doc ID) | Unique proof ID |
| `requestId` | String | Target PaymentRequest ID |
| `groupId` | String | Group ID |
| `uploadedByUid` | String | UID of payer who uploaded the proof |
| `uploadedByName` | String | Name of uploading payer |
| `storagePath` | String | Firebase Storage path: `payment_proofs/{groupId}/{filename}` |
| `downloadUrl` | String | Accessible HTTPS URL |
| `verificationStatus` | String | `UNVERIFIED`, `VERIFIED`, or `REJECTED` |
| `notes` | String | Optional reference / transaction note |
| `submittedAt` | Timestamp | Timestamp of upload |
| `verifiedAt` | Timestamp? | Timestamp when requester verified proof |

---

### 1.6 `requestEvents`
Auditable event log tracking all state transitions and notifications.

| Field | Type | Description |
|---|---|---|
| `eventId` | String (Doc ID) | Unique event ID |
| `requestId` | String | Request ID |
| `groupId` | String | Group ID |
| `actorUid` | String | UID of actor (or `SYSTEM`) |
| `actorName` | String | Name of actor |
| `eventType` | String | `REQUEST_CREATED`, `REQUEST_APPROVED`, `REQUEST_REJECTED`, `PROOF_SUBMITTED`, `PAYMENT_VERIFIED`, `NOTIFICATION_DISPATCHED` |
| `details` | String | Human-readable explanation of transition |
| `timestamp` | Timestamp | Server timestamp |

---

## 2. State Machine Rules

```
                      ┌──────────────┐
                      │   PENDING    │
                      └──┬────┬────┬─┘
         Payer Accepts   │    │    │ Payer Rejects / Requester Cancels
                         │    │    ▼
                         │    │ ┌──────────┐
                         │    │ │ REJECTED │ (Terminal)
                         │    │ └──────────┘
                         │    ▼ Timeout (30m)
                         │ ┌──────────┐
                         │ │ EXPIRED  │ (Terminal)
                         │ └──────────┘
                         ▼
                  ┌──────────────┐
                  │   APPROVED   │ (Payer launched UPI)
                  └──┬───────────┘
   Uploads Proof     │
                     ▼
             ┌────────────────┐
             │PROOF_SUBMITTED │ (Screenshot uploaded, unverified)
             └───────┬────────┘
  Requester Confirms │
  with Merchant      ▼
             ┌────────────────┐
             │ VERIFIED_PAID  │ (Terminal - Settled)
             └────────────────┘
```

---

## 3. Recommended Firestore Composite Indexes
To ensure fast queries on large datasets, create the following composite indexes in Firebase Console:

1. **Collection**: `paymentRequests`
   - Fields: `groupId` (ASCENDING), `createdAt` (DESCENDING)
2. **Collection**: `paymentRequests`
   - Fields: `groupId` (ASCENDING), `status` (ASCENDING), `createdAt` (DESCENDING)
3. **Collection**: `requestEvents`
   - Fields: `requestId` (ASCENDING), `timestamp` (ASCENDING)
4. **Collection**: `groupInvitations`
   - Fields: `code` (ASCENDING), `status` (ASCENDING)
