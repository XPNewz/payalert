-- ==============================================================================
-- PayAlert: Supabase Database Schema Migration
-- ==============================================================================
-- Run this script in your Supabase SQL Editor:
-- Go to: Supabase Dashboard -> SQL Editor -> New Query -> Paste & Run
-- ==============================================================================

-- 1. Ensure 'payment_requests' table exists with all required columns
CREATE TABLE IF NOT EXISTS public.payment_requests (
    request_id TEXT PRIMARY KEY,
    group_id TEXT NOT NULL,
    group_name TEXT DEFAULT '',
    requester_uid TEXT NOT NULL,
    requester_name TEXT DEFAULT '',
    selected_payer_uid TEXT NOT NULL,
    selected_payer_name TEXT DEFAULT '',
    merchant_name TEXT DEFAULT '',
    merchant_upi_id TEXT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    currency TEXT DEFAULT 'INR',
    description TEXT DEFAULT '',
    transaction_ref TEXT DEFAULT '',
    payment_uri TEXT DEFAULT '',
    status TEXT DEFAULT 'PENDING',
    proof_id TEXT,
    proof_image_url TEXT,
    verified_by_uid TEXT,
    verified_by_name TEXT,
    created_at TIMESTAMPTZ DEFAULT timezone('utc', now()),
    expires_at TIMESTAMPTZ,
    approved_at TIMESTAMPTZ,
    rejected_at TIMESTAMPTZ,
    proof_submitted_at TIMESTAMPTZ,
    verified_at TIMESTAMPTZ
);

-- 2. Add any columns that might be missing if the table was created earlier.
--    IMPORTANT: If you see a PGRST204 "Could not find the 'approved_at' column" error
--    in the app (visible on the Confirm Request screen), it means your existing table
--    is missing timestamp columns added in a later migration.
--    Run this ALTER TABLE in your Supabase SQL Editor to fix it:
ALTER TABLE public.payment_requests
    ADD COLUMN IF NOT EXISTS currency TEXT DEFAULT 'INR',
    ADD COLUMN IF NOT EXISTS description TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS transaction_ref TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS payment_uri TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS proof_id TEXT,
    ADD COLUMN IF NOT EXISTS proof_image_url TEXT,
    ADD COLUMN IF NOT EXISTS verified_by_uid TEXT,
    ADD COLUMN IF NOT EXISTS verified_by_name TEXT,
    ADD COLUMN IF NOT EXISTS group_name TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS selected_payer_name TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS approved_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS rejected_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS proof_submitted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ;

-- 3. Enable Row Level Security (RLS) and allow anon access
ALTER TABLE public.payment_requests ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies 
        WHERE tablename = 'payment_requests' 
          AND policyname = 'Allow public access to payment_requests'
    ) THEN
        CREATE POLICY "Allow public access to payment_requests"
            ON public.payment_requests
            FOR ALL
            TO anon, authenticated
            USING (true)
            WITH CHECK (true);
    END IF;
END $$;
