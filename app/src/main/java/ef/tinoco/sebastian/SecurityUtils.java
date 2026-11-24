package ef.tinoco.sebastian;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class SecurityUtils {

    /**
     * HU08 & HU17: Genera el hash SHA-256 de una cadena (por ejemplo, el PIN de 4 dígitos)
     * para no almacenar el PIN en texto plano.
     */
    public static String hashPin(String pin) {
        if (pin == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(pin.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return pin;
        }
    }

    /**
     * HU08: Valida si un PIN ingresado coincide con el hash almacenado.
     */
    public static boolean validatePin(String inputPin, String storedPinHash) {
        if (inputPin == null || storedPinHash == null) return false;
        String hashedInput = hashPin(inputPin);
        return hashedInput.equals(storedPinHash);
    }
}
