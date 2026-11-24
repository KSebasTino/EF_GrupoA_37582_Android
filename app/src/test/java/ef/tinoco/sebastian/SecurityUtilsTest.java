package ef.tinoco.sebastian;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class SecurityUtilsTest {

    @Test
    public void testHashPinGeneratesValidSha256() {
        String pin = "1234";
        String hash1 = SecurityUtils.hashPin(pin);
        String hash2 = SecurityUtils.hashPin(pin);

        // SHA-256 debe ser determinista y de 64 caracteres hex
        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
        assertNotEquals("1234", hash1);
    }

    @Test
    public void testValidatePinSuccessAndFailure() {
        String pinCorrecto = "4321";
        String pinHash = SecurityUtils.hashPin(pinCorrecto);

        // HU08: PIN correcto permite desactivar la alerta
        assertTrue(SecurityUtils.validatePin("4321", pinHash));

        // PIN incorrecto debe ser rechazado
        assertFalse(SecurityUtils.validatePin("0000", pinHash));
        assertFalse(SecurityUtils.validatePin("1234", pinHash));
    }
}
