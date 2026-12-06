package data_access.supabase;

/** Reports whether the public Supabase connection environment variables are configured. */
public class SupabaseConnectionTest {

  /**
   * Prints configuration availability without printing the configured values.
   *
   * @param args unused command-line arguments
   */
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
