package araiza.david.tuinventariomovil.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PreferenciasTest {

    @Test
    public void aLaUrlSeLeAnadeLaBarraFinalQueExigeRetrofit() {
        assertEquals("https://api.com/", Preferencias.normalizarUrl("https://api.com"));
        assertEquals("https://api.com/", Preferencias.normalizarUrl("https://api.com/"));
        assertEquals("https://api.com/", Preferencias.normalizarUrl("  https://api.com  "));
    }

    @Test
    public void unaUrlVaciaEquivaleANoTenerUrl() {
        assertNull(Preferencias.normalizarUrl(null));
        assertNull(Preferencias.normalizarUrl(""));
        assertNull(Preferencias.normalizarUrl("   "));
    }

    @Test
    public void seExigeEsquemaHttpParaEvitarDireccionesQueRetrofitRechaza() {
        assertTrue(Preferencias.urlValida("https://mi-servidor.com"));
        assertTrue(Preferencias.urlValida("http://192.168.1.50:8080"));
        assertFalse(Preferencias.urlValida("mi-servidor.com"));
        assertFalse(Preferencias.urlValida("ftp://mi-servidor.com"));
        assertFalse(Preferencias.urlValida(null));
        assertFalse(Preferencias.urlValida("https://"));
    }
}
