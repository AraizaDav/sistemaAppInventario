package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class RitmoSincronizacionTest {

    private static final long MINIMO = 15_000L;
    private static final long MAXIMO = 60_000L;

    private RitmoSincronizacion nuevo() {
        return new RitmoSincronizacion(MINIMO, MAXIMO);
    }

    @Test
    public void empiezaEnElRitmoRapido() {
        assertEquals(MINIMO, nuevo().intervaloMs());
    }

    @Test
    public void sinCambiosLaEsperaSeVaDoblando() {
        RitmoSincronizacion ritmo = nuevo();
        assertEquals(30_000L, ritmo.siguiente(false));
        assertEquals(60_000L, ritmo.siguiente(false));
    }

    @Test
    public void laEsperaNoPasaDelTecho() {
        RitmoSincronizacion ritmo = nuevo();
        for (int i = 0; i < 20; i++) {
            ritmo.siguiente(false);
        }
        assertEquals(MAXIMO, ritmo.intervaloMs());
    }

    @Test
    public void unCambioDevuelveElRitmoRapido() {
        // Es el caso que importa: si alguien esta editando, hay que seguirlo de cerca.
        RitmoSincronizacion ritmo = nuevo();
        ritmo.siguiente(false);
        ritmo.siguiente(false);
        assertEquals(MINIMO, ritmo.siguiente(true));
    }

    @Test
    public void reiniciarVuelveAlMinimoAlEntrarEnLaPantalla() {
        RitmoSincronizacion ritmo = nuevo();
        ritmo.siguiente(false);
        ritmo.siguiente(false);
        assertEquals(MINIMO, ritmo.reiniciar());
        assertEquals(MINIMO, ritmo.intervaloMs());
    }

    @Test
    public void unRangoImposibleSeRechazaAlConstruir() {
        assertThrows(IllegalArgumentException.class, () -> new RitmoSincronizacion(0, 100));
        assertThrows(IllegalArgumentException.class, () -> new RitmoSincronizacion(100, 50));
    }
}
