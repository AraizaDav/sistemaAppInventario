package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Date;

/**
 * El servidor emite las fechas en UTC con un número variable de decimales de
 * segundo, que ningún parser estándar acepta tal cual. Un fallo aquí no rompe nada
 * visiblemente: solo muestra la hora equivocada en el historial, que es peor.
 */
public class FechasTest {

    /** 7 de agosto de 2026, 20:33:40,596 UTC, en milisegundos desde la época. */
    private static final long INSTANTE = 1786134820596L;

    @Test
    public void interpretaLosSieteDecimalesQueEmiteDotNet() {
        Date fecha = Fechas.interpretar("2026-08-07T20:33:40.5966667");
        assertNotNull(fecha);
        assertEquals(INSTANTE, fecha.getTime());
    }

    @Test
    public void interpretaTambienSinDecimales() {
        Date fecha = Fechas.interpretar("2026-08-07T20:33:40");
        assertNotNull(fecha);
        assertEquals(INSTANTE - 596, fecha.getTime());
    }

    @Test
    public void interpretaConMenosDeTresDecimales() {
        // .5 son 500 ms, no 5: rellenar por la derecha con ceros es lo correcto.
        Date fecha = Fechas.interpretar("2026-08-07T20:33:40.5");
        assertNotNull(fecha);
        assertEquals(INSTANTE - 96, fecha.getTime());
    }

    @Test
    public void aceptaElSufijoZDeUtc() {
        Date conZ = Fechas.interpretar("2026-08-07T20:33:40.596Z");
        Date sinZ = Fechas.interpretar("2026-08-07T20:33:40.596");
        assertNotNull(conZ);
        assertEquals(sinZ, conZ);
    }

    @Test
    public void seLeeComoUtcYNoComoHoraLocal() {
        // Si se interpretara en la zona del móvil, el instante saldría desplazado
        // varias horas y el historial contaría una hora que no fue.
        Date fecha = Fechas.interpretar("1970-01-01T00:00:00.000");
        assertNotNull(fecha);
        assertEquals(0L, fecha.getTime());
    }

    @Test
    public void loQueNoEsUnaFechaDevuelveNull() {
        assertNull(Fechas.interpretar(null));
        assertNull(Fechas.interpretar(""));
        assertNull(Fechas.interpretar("   "));
        assertNull(Fechas.interpretar("ayer por la tarde"));
        assertNull(Fechas.interpretar("2026-13-45T99:99:99"));
    }

    @Test
    public void unaFechaIlegibleSeMuestraTalCual() {
        // Enseñar algo raro es mejor que dejar el hueco vacío sin explicación.
        assertEquals("no es una fecha", Fechas.legible("no es una fecha"));
        assertEquals("", Fechas.legible(null));
    }

    @Test
    public void unaFechaValidaSeFormatea() {
        String texto = Fechas.legible("2026-08-07T20:33:40.5966667");
        // El formato depende del idioma del móvil, así que solo se comprueba que
        // dejó de ser la cadena ISO original.
        assertNotNull(texto);
        assertEquals(false, texto.contains("T20:33:40"));
    }
}
