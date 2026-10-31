package com.payalert.app.data.config

/**
 * Configuration for 100% FREE Supabase Storage.
 *
 * How to get your credentials (No credit card needed!):
 * 1. Go to https://supabase.com and create a free project.
 * 2. In your Supabase dashboard, go to "Project Settings" -> "API".
 * 3. Copy the "Project URL" and paste it into [projectUrl] below.
 * 4. Copy the "anon / public" API Key and paste it into [anonKey] below.
 * 5. Go to "Storage" in the left sidebar, click "New bucket", name it "payment-proofs",
 *    and toggle "Public bucket" ON.
 */
object SupabaseConfig {

    /**
     * Your Supabase Project URL.
     * Example: "https://abcdefghijklmnopqr.supabase.co"
     */
    var projectUrl: String = "https://qpehzsrkquvesmudepfw.supabase.co"

    /**
     * Your Supabase anon public API key.
     * Example: "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
     */
    var anonKey: String = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InFwZWh6c3JrcXV2ZXNtdWRlcGZ3Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI4NDA0MDgsImV4cCI6MjEwODQxNjQwOH0.Fe8Wk_CTClRWoBn0zFfzbFQ-aFL5qB4sqGBEZtTjQAI"

    /**
     * Name of the public storage bucket in Supabase.
     */
    var bucketName: String = "payment-proofs"

    /**
     * Helper to verify if user has replaced placeholder credentials.
     */
    val isConfigured: Boolean
        get() = projectUrl.isNotBlank() &&
                anonKey.isNotBlank() &&
                !projectUrl.contains("your-project-id") &&
                !anonKey.contains("your-anon-key")
}
