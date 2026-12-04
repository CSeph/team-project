
package data_access.supabase;

public class SupabaseConnectionTest {

    public static void main(String[] args) {

        String url = System.getenv("SUPABASE_URL");
        String key = System.getenv("SUPABASE_KEY");

        if (url == null || url.isEmpty()) {
            System.out.println("SUPABASE_URL is missing.");
        } else {
            System.out.println("SUPABASE_URL is configured!");
        }

        if (key == null || key.isEmpty()) {
            System.out.println("SUPABASE_KEY is missing.");
        } else {
            System.out.println("SUPABASE_KEY is configured!");
        }
    }
}
