# PayAlert Comprehensive Testing Checklist

This checklist documents the verification scenarios for authentication, group sharing, UPI payment request lifecycle, targeted ringing notifications, payment proof verification, and security rules.

---

## 1. Authentication & Session Management
- [x] **User Registration**: Register new user with display name, email, and password. Profile and FCM token saved to `/users/{uid}` in Firestore.
- [x] **Input Validation**: Rejects empty display name, malformed emails, and passwords shorter than 6 characters.
- [x] **Sign In & Sign Out**: Authenticates existing user and updates FCM device token. Sign-out clears local token to prevent stray push alerts.
- [x] **Session Persistence**: Session remains active across app restarts.
- [x] **Password Recovery**: Dispatches recovery email via Firebase Auth.
- [x] **Profile Name Update**: Updates both Firebase Auth user profile and Firestore document.

---

## 2. Groups & Invitations
- [x] **Create Group**: Any authenticated user can create a group. Automatically generates a 6-character random invitation code and initial 7-day expiration.
- [x] **Join Group via Code**: User enters 6-character code; app validates code existence and expiration, previews group name, and adds user to `memberUids` atomically.
- [x] **Duplicate Membership Prevention**: Joining an existing group again is idempotent and does not corrupt membership lists.
- [x] **Invalid Code Handling**: Rejects invalid, non-existent, expired, or revoked invitation codes with clear error messages.
- [x] **Multi-Group Switcher**: Users belonging to multiple groups can switch active group smoothly from the top app bar.
- [x] **View Members**: Displays list of group members with names, emails, and an indicator for current user.

---

## 3. Merchant QR Scanning & UPI Parsing
- [x] **CameraX QR Scanning**: Opens camera and decodes merchant UPI QR codes using ML Kit / ZXing barcode scanner.
- [x] **UPI Parameter Extraction**: Accurately parses merchant UPI ID (`pa`), merchant name (`pn`), amount (`am`), currency (`cu`), and note (`tn`).
- [x] **Manual UPI ID Fallback**: If QR scanner is unavailable or user chooses manual entry, allows typing merchant UPI ID (validated against UPI syntax) and optional name.
- [x] **Amount Editing**: User can enter or adjust the requested payment amount even if the scanned QR contains an amount. Rejects amounts <= 0.
- [x] **UPI ID Protection**: Merchant UPI ID is never altered or redirected.
- [x] **Pre-filled UPI QR Generation**: Generates a standard `upi://pay` QR code Bitmap pre-filled with the exact requested amount and description.

---

## 4. Payment Request & Targeted Notifications
- [x] **Payer Selection**: Requester selects one member from the group. External users cannot be selected.
- [x] **Shared Visibility**: Request is saved to group collection and appears in the shared dashboard for all authorized group members.
- [x] **Targeted Ringing Alert**: Backend dispatches high-priority push notification strictly to the selected payer's device. Other members do NOT receive the ringing alert.
- [x] **High-Priority Notification Channel**: Notification channel configured with `IMPORTANCE_HIGH`, lockscreen visibility, and custom vibration.
- [x] **Incoming Alert Screen**: Call-style incoming alert wakes device and displays requester name, merchant, amount, purpose, and "VIEW REQUEST" / "REJECT" actions.
- [x] **Notification Actions**: Clicking "VIEW REQUEST" navigates directly to the payment screen; clicking "REJECT" triggers atomic rejection.

---

## 5. UPI Payment Handoff & Proof Submission
- [x] **Open with UPI**: Queries package manager for installed UPI applications (`upi://pay`), presents system app chooser or launches UPI app with pre-filled amount and merchant details.
- [x] **Missing UPI App Handling**: Displays actionable prompt to scan the generated QR directly if no UPI app is installed.
- [x] **State Transition (PENDING → APPROVED)**: Payer launching payment transitions request status to `APPROVED`.
- [x] **Payment Proof Upload**: Payer selects screenshot from gallery, compresses image to stay within 5MB, uploads to Firebase Storage (`payment_proofs/{groupId}/{filename}`), and transitions status to `PROOF_SUBMITTED`.
- [x] **Requester Proof Viewing**: Requester can open submitted screenshot full-screen to show shopkeeper for verification, with share capability.
- [x] **Merchant Verification Workflow**: Status clearly distinguishes `PROOF_SUBMITTED` from `VERIFIED_PAID`. Requester confirms verification with shopkeeper, updating state to `VERIFIED_PAID` with audit log.

---

## 6. Security & Backend Invariants
- [x] **Group Authorization**: Firestore rules prevent users from reading or writing requests/proofs of groups they do not belong to.
- [x] **State Machine Validation**: Clients cannot jump directly from `PENDING` to `VERIFIED_PAID`. Only assigned payer can approve/reject/upload proof. Only requester can verify.
- [x] **Immutable Audit Log**: `requestEvents` collection is write-only for audit tracking and cannot be modified or deleted.
- [x] **Storage Protection**: Uploads restricted to images under 5MB.
- [x] **No Hardcoded Secrets**: No service account private keys or privileged credentials stored in client code.
