package data_access.supabase;

public class SupabaseSession {

    private final String userId;
    private final String username;
    private final String accessToken;
    private final String refreshToken;

    public SupabaseSession(
            String userId,
            String username,
            String accessToken,
            String refreshToken) {

        this.userId = userId;
        this.username = username;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public SupabaseSession withUsername(String newUsername) {
        return new SupabaseSession(userId, newUsername, accessToken, refreshToken);
    }
}