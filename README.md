# PayAlert — Group-Based UPI Payment Request, Targeted Alert & Verification System

PayAlert is a production-ready Android application enabling users in a shared group (family, roommates, travel groups) to create payment requests, assign a specific group member as the payer, dispatch a targeted high-priority ringing alert to that payer, facilitate instant UPI payment handoff, and securely submit and verify payment proof.

---

## Key Features

1. **Group-Based Coordination**:
   - Any member can create a group with a 6-character random invitation code.
   - Any authenticated user can join via invitation code with instant confirmation.
   - Multi-group switcher supports switching between multiple family/friend circles.
2. **Merchant QR Scanner & UPI URI Engine**:
   - CameraX + ML Kit / ZXing barcode scanner decodes merchant UPI QR codes.
   - Extracts merchant UPI ID, merchant name, amount, currency, and note.
   - Manual UPI ID fallback if scanner is unavailable or for custom payees.
   - Generates standardized pre-filled `upi://pay` QR codes with requested amounts.
3. **Targeted Ringing Alerts**:
   - Request appears in the group dashboard for **all** authorized members.
   - High-priority ringing push notification is dispatched **strictly to the selected payer**.
   - Incoming call-style alert screen wakes locked device with sound and repeating vibration.
   - Notification actions: **VIEW REQUEST** and **REJECT**.
4. **UPI Handoff & Payment Proof**:
   - **OPEN WITH UPI**: Launches compatible UPI apps (Google Pay, PhonePe, Paytm, BHIM) with pre-filled details.
   - **Payment Proof Upload**: Payer uploads payment screenshot to Firebase Storage.
   - **Full-Screen Proof Display**: Requester opens screenshot full-screen to show shopkeeper.
   - **Merchant Verification Workflow**: Clear separation between user-submitted proof and verified settlement.
5. **Robust State Machine & Security**:
   - States: `PENDING` → `APPROVED` → `PROOF_SUBMITTED` → `VERIFIED_PAID` (or `REJECTED`, `EXPIRED`, `PAYMENT_FAILED`).
   - Strict Firestore and Firebase Storage security rules enforce group authorization.
   - Auditable event log in `requestEvents` records actors and timestamps for all transitions.

---

## Technology Stack

- **Android Platform**: Kotlin, Jetpack Compose, Material 3
- **Camera & Scanning**: CameraX, Google ML Kit Barcode Scanning, ZXing Core
- **Backend & Cloud**:
  - Firebase Authentication
  - Cloud Firestore
  - Firebase Cloud Messaging (FCM)
  - Firebase Storage
  - Firebase Cloud Functions (TypeScript)
- **UPI Integration**: Deep links (`upi://pay?pa=...&pn=...&am=...&cu=INR&tn=...`), Android 11+ Package Visibility (`<queries>`)

---

## Project Structure

```
PayAlert/
├── app/
│   ├── build.gradle.kts
│   ├── google-services.json
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/payalert/app/
│       │   │   ├── PayAlertApplication.kt
│       │   │   ├── data/
│       │   │   │   ├── model/         (User, Group, PaymentRequest, PaymentProof, RequestEvent)
│       │   │   │   ├── repository/    (AuthRepository, GroupRepository, PaymentRepository, StorageRepository)
│       │   │   │   ├── upi/           (UpiUriParser, UpiPaymentManager)
│       │   │   │   └── qr/            (QrCodeGenerator)
│       │   │   ├── service/           (PayAlertFcmService, NotificationHelper, AlertRingtonePlayer)
│       │   │   └── ui/
│       │   │       ├── MainActivity.kt
│       │   │       ├── IncomingAlertActivity.kt
│       │   │       ├── theme/         (Color, Theme, Type)
│       │   │       ├── components/    (StatusBadge, RequestCard, QrCodeView, CommonComponents)
│       │   │       ├── navigation/    (Screen, PayAlertNavHost)
│       │   │       └── screens/       (auth, group, request, payer, proof, history, settings)
│       │   └── res/                   (values, xml, drawables)
│       └── test/                      (UpiUriParserTest, PaymentRequestStateTest, GroupInvitationTest)
├── functions/                         (Firebase Cloud Functions in TypeScript)
├── firestore.rules                    (Strict Firestore Security Rules)
├── storage.rules                      (Strict Firebase Storage Security Rules)
├── firebase.json
├── DATABASE_SCHEMA.md
├── FIREBASE_SETUP.md
└── TESTING_CHECKLIST.md
```

---

## Building the Project & Generating APK

### 1. Build Debug APK
Run the following command from the project root:
```powershell
$env:JAVA_HOME = "C:\Users\Saurabh katiyar\Documents\Asmit\jdk17\jdk-17.0.20.1+1"
.\gradlew.bat assembleDebug
```
The output APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### 2. Run Unit Tests
```powershell
$env:JAVA_HOME = "C:\Users\Saurabh katiyar\Documents\Asmit\jdk17\jdk-17.0.20.1+1"
.\gradlew.bat testDebugUnitTest
```

---

## Documentation Deliverables
- [DATABASE_SCHEMA.md](file:///c:/Users/Saurabh%20katiyar/Documents/Asmit/Pay_alert/DATABASE_SCHEMA.md): Complete Firestore schema, field types, and state machine transitions.
- [FIREBASE_SETUP.md](file:///c:/Users/Saurabh%20katiyar/Documents/Asmit/Pay_alert/FIREBASE_SETUP.md): Step-by-step instructions to configure Firebase Auth, Firestore, Storage, and deploy Cloud Functions.
- [TESTING_CHECKLIST.md](file:///c:/Users/Saurabh%20katiyar/Documents/Asmit/Pay_alert/TESTING_CHECKLIST.md): Verification matrix covering all 20 required workflows.
