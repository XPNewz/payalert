# PayAlert — Firebase Backend Setup Guide

This guide walks through configuring Firebase Authentication, Cloud Firestore, Firebase Storage, Cloud Messaging (FCM), and Cloud Functions for the PayAlert Android application.

---

## 1. Create a Firebase Project
1. Navigate to the [Firebase Console](https://console.firebase.google.com/).
2. Click **Add Project** and enter a name (e.g., `PayAlert`).
3. (Optional) Enable Google Analytics and click **Create Project**.

---

## 2. Register Android Application
1. In project overview, click the Android icon to register an app.
2. Enter the Package Name:
   - For Debug: `com.payalert.app.debug` (or `com.payalert.app`)
   - For Release: `com.payalert.app`
3. Download the generated `google-services.json` file.
4. Replace the template file at:
   `app/google-services.json`

---

## 3. Enable Firebase Authentication
1. In the Firebase Console sidebar, go to **Build** → **Authentication**.
2. Click **Get Started**.
3. Under the **Sign-in method** tab, select **Email/Password**.
4. Enable the **Email/Password** toggle and click **Save**.

---

## 4. Set Up Cloud Firestore
1. In the sidebar, select **Build** → **Firestore Database**.
2. Click **Create Database**.
3. Select **Production Mode** and choose a cloud region close to your users (e.g. `asia-south1` for India).
4. Deploy the security rules using the Firebase CLI:
   ```bash
   firebase deploy --only firestore:rules
   ```
   Or paste the contents of `firestore.rules` directly into the Firestore **Rules** tab in the console and click **Publish**.

---

## 5. Storage for Payment Proofs (100% Free with Supabase)
Firebase Cloud Storage may ask for a paid Blaze plan or credit card. **PayAlert uses Supabase Storage instead, which is 100% free with NO credit card required.**

To set up Supabase Storage in 2 minutes:
1. Follow the step-by-step instructions in [SUPABASE_SETUP.md](SUPABASE_SETUP.md).
2. Enter your project URL and public anon key in `app/src/main/java/com/payalert/app/data/config/SupabaseConfig.kt`.
3. If you do not configure Supabase yet, PayAlert automatically uses its built-in zero-cost In-Database Firestore fallback. You never need to pay for Firebase Storage!

---

## 6. Set Up Firebase Cloud Messaging (FCM)
1. In the sidebar, go to **Project Settings** (gear icon) → **Cloud Messaging**.
2. Under **Firebase Cloud Messaging API (V1)**, ensure the API is enabled.
3. In Android 13+ (API 33+), the app will automatically request notification permission when launched.

---

## 7. Deploy Cloud Functions
The cloud functions handle targeted ringing push notifications and automatic expiration:
1. Ensure Node.js 18+ is installed:
   ```bash
   node -v
   ```
2. Navigate to the `functions/` directory:
   ```bash
   cd functions
   npm install
   npm run build
   ```
3. Deploy functions using Firebase CLI:
   ```bash
   firebase deploy --only functions
   ```

---

## 8. Verifying Connection
1. Launch the app on an Android device or emulator.
2. Register a new user with email and password.
3. Verify that the new user document appears in the `users` collection in Firestore with their generated `fcmToken`.
