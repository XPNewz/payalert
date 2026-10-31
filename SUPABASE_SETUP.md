# PayAlert — 100% Free Supabase Storage Setup Guide

This guide explains how to use **Supabase Storage** for storing payment proof screenshots in PayAlert **for 100% FREE** without needing any credit card or paid Firebase Blaze plan.

---

## Why Supabase Storage?
- **100% Free**: 1 GB free storage, 2 GB free bandwidth, and unlimited uploads per month.
- **No Credit Card Required**: Sign up using your GitHub or Google account with zero billing details.
- **Public & High-Speed CDN**: Fast direct HTTPS URLs (`https://<project-ref>.supabase.co/storage/v1/object/public/...`) for instant screenshot display in the app.

---

## 4-Step Setup Guide

### Step 1: Create a Free Supabase Project
1. Go to [supabase.com](https://supabase.com) and click **Start your project**.
2. Sign in with GitHub or your email.
3. Click **New Project**:
   - **Name**: `PayAlert`
   - **Database Password**: Choose any password (e.g. `PayAlertSecure123!`)
   - **Region**: Select the closest region to you (e.g., `South Asia (Mumbai)`).
   - **Pricing Plan**: Select **Free tier ($0/month)**.
4. Click **Create new project** (takes ~1 minute to initialize).

---

### Step 2: Create the `payment-proofs` Storage Bucket
1. In the Supabase left sidebar, click the **Storage** icon (bucket icon).
2. Click **New bucket**.
3. In the bucket modal:
   - **Bucket Name**: `payment-proofs` (exact name)
   - **Public bucket**: **Toggle ON (Checked)** *(This allows the app to fetch and display the screenshot without complicated token handshakes)*.
4. Click **Save**.

---

### Step 3: Copy Your Project URL & Anon Public Key
1. In the Supabase left sidebar, click the **Project Settings** (gear icon at the bottom).
2. Click **API** under the Configuration section.
3. Under **Project URL**, copy the URL (e.g. `https://abcdefghijklmnopqrst.supabase.co`).
4. Under **Project API keys**, copy the `anon` / `public` key (e.g. `eyJhbGciOiJIUzI1NiIsInR5c...`).

---

### Step 4: Paste Into PayAlert App
Open the file:
[`app/src/main/java/com/payalert/app/data/config/SupabaseConfig.kt`](file:///c:/Users/Saurabh%20katiyar/Documents/Asmit/Pay_alert/app/src/main/java/com/payalert/app/data/config/SupabaseConfig.kt)

Update the values with your credentials:
```kotlin
object SupabaseConfig {
    var projectUrl: String = "https://YOUR_PROJECT_REF.supabase.co"
    var anonKey: String = "YOUR_ANON_PUBLIC_KEY"
    var bucketName: String = "payment-proofs"
}
```

---

### Step 5: Run Database Schema in Supabase SQL Editor
1. In the Supabase left sidebar, click the **SQL Editor** icon (`>_`).
2. Click **New query**.
3. Copy all contents from [`supabase_schema.sql`](file:///c:/Users/Saurabh%20katiyar/Documents/Asmit/Pay_alert/supabase_schema.sql) and paste them into the editor.
4. Click **Run** (or press Ctrl+Enter / Cmd+Enter).
5. All required columns (`currency`, `description`, `payment_uri`, `approved_at`, `rejected_at`, etc.) are now safely created!

---

## Built-In Safety Fallback
If you haven't entered your Supabase credentials yet:
- The PayAlert application includes an automatic **In-Database Base64 Fallback**.
- Screenshots are automatically compressed (~50 KB) and stored directly in your free Cloud Firestore database.
- The app will **NEVER crash or fail to upload** even before you configure Supabase!

---

## Verifying the Setup
1. Open PayAlert on your phone.
2. Accept a payment request and tap **UPLOAD PAYMENT SCREENSHOT**.
3. Select any screenshot and tap **SUBMIT PAYMENT PROOF**.
4. Check your Supabase dashboard under **Storage** → `payment-proofs` to see the uploaded image file!
