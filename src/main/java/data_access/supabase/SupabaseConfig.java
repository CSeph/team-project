
package data_access.supabase;

public class SupabaseConfig {

    public static final String SUPABASE_URL =
            System.getenv("SUPABASE_URL");

    public static final String SUPABASE_KEY =
            System.getenv("SUPABASE_KEY");

    public static boolean isConfigured() {
        return SUPABASE_URL != null
                && !SUPABASE_URL.isEmpty()
                && SUPABASE_KEY != null
                && !SUPABASE_KEY.isEmpty();
    }
}