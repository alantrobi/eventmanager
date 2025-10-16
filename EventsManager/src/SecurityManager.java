import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class SecurityManager {
    public static String hashPasscode(String passcode) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(passcode.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean verifyPasscode(String plain, String storedHash) {
        if (plain == null || storedHash == null) {
            return false;
        }
        return hashPasscode(plain).equals(storedHash);
    }
}