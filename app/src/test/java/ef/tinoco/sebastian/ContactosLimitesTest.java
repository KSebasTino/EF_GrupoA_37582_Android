package ef.tinoco.sebastian;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ContactosLimitesTest {

    @Test
    public void testMaximoCincoContactosRule() {
        List<Contacto> contactos = new ArrayList<>();

        // Registrar 5 contactos válidos (HU03)
        for (int i = 1; i <= 5; i++) {
            boolean sePuedeAgregar = contactos.size() < ContactosActivity.MAX_CONTACTOS;
            assertTrue("Debería permitir agregar el contacto " + i, sePuedeAgregar);
            if (sePuedeAgregar) {
                contactos.add(new Contacto("id_" + i, "Contacto " + i, "98765432" + i, true, "2025-01-01"));
            }
        }

        assertEquals(5, contactos.size());

        // Intentar registrar el 6to contacto (HU03 Criterio de Aceptación)
        boolean sePuedeAgregarSexto = contactos.size() < ContactosActivity.MAX_CONTACTOS;
        assertFalse("El sistema DEBE impedir registrar un 6º contacto", sePuedeAgregarSexto);
    }
}
