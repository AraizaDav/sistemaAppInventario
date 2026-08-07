package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RolTest {

    @Test
    public void reconoceLasVariantesDeAdministrador() {
        assertEquals(Rol.ADMIN, Rol.desde("Admin"));
        assertEquals(Rol.ADMIN, Rol.desde("admin"));
        assertEquals(Rol.ADMIN, Rol.desde("Administrador"));
        assertEquals(Rol.ADMIN, Rol.desde("  ADMIN  "));
    }

    @Test
    public void reconoceLasVariantesDeUsuario() {
        assertEquals(Rol.USUARIO, Rol.desde("User"));
        assertEquals(Rol.USUARIO, Rol.desde("Usuario"));
    }

    @Test
    public void unRolInesperadoNoSeConfundeConUsuario() {
        assertEquals(Rol.DESCONOCIDO, Rol.desde(null));
        assertEquals(Rol.DESCONOCIDO, Rol.desde(""));
        assertEquals(Rol.DESCONOCIDO, Rol.desde("invitado"));
    }

    @Test
    public void soloAdminTienePermisosDeAdministracion() {
        assertTrue(Rol.ADMIN.esAdmin());
        assertFalse(Rol.USUARIO.esAdmin());
        assertFalse(Rol.DESCONOCIDO.esAdmin());
    }
}
