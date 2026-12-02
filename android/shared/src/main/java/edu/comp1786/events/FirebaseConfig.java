package edu.comp1786.events;

/** Firebase client configuration is public. Passwords and ID tokens are never embedded. */
public final class FirebaseConfig {
    public static final String DATABASE_URL="https://comp1786-events-261118-a7c9-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String API_KEY="AIzaSyBK7H8jkm53-H1QB6AvVzdX061qEjq66Ec";
    public static final String ADMIN_EMAIL="cw-admin@comp1786.example";
    private FirebaseConfig() { }
    public static boolean isDatabase(String address) {
        try {
            java.net.URI uri=java.net.URI.create(address);
            String host=uri.getHost();
            return "https".equals(uri.getScheme()) && host!=null &&
                (host.endsWith(".firebasedatabase.app") || host.endsWith(".firebaseio.com")) &&
                uri.getUserInfo()==null && uri.getQuery()==null && uri.getFragment()==null &&
                (uri.getPath().isEmpty() || "/".equals(uri.getPath()));
        } catch(Exception invalid) { return false; }
    }
}
