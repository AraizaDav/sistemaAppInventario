package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

/**
 * El texto de antigüedad es lo único que le dice al usuario si puede fiarse de lo
 * que ve. Decir «hace 1 h» cuando han pasado dos, o «hace 0 min», le haría tomar
 * decisiones sobre un inventario más viejo de lo que cree.
 */
public class TiempoRelativoTest {

    private static final TiempoRelativo.Plantilla PLANTILLA = new TiempoRelativo.Plantilla(
            "hace un momento", "hace %1$d min", "hace %1$d h",
            // Igual que en la app: el texto de los dias depende de la cantidad.
            cantidad -> cantidad == 1 ? "hace 1 día" : "hace " + cantidad + " días");

    private static final long AHORA = 1_800_000_000_000L;

    private static String hace(long cantidad, TimeUnit unidad) {
        return TiempoRelativo.describir(AHORA - unidad.toMillis(cantidad), AHORA, PLANTILLA);
    }

    @Test
    public void lomuyRecienteNoDaCifra() {
        assertEquals("hace un momento", hace(0, TimeUnit.SECONDS));
        assertEquals("hace un momento", hace(59, TimeUnit.SECONDS));
    }

    @Test
    public void apartirDeUnMinutoSeCuentanMinutos() {
        assertEquals("hace 1 min", hace(1, TimeUnit.MINUTES));
        assertEquals("hace 45 min", hace(45, TimeUnit.MINUTES));
        assertEquals("hace 59 min", hace(59, TimeUnit.MINUTES));
    }

    @Test
    public void alLlegarALaHoraSeCambiaDeUnidad() {
        assertEquals("hace 1 h", hace(60, TimeUnit.MINUTES));
        assertEquals("hace 23 h", hace(23, TimeUnit.HOURS));
    }

    @Test
    public void alLlegarAlDiaSeCambiaDeUnidad() {
        assertEquals("hace 5 días", hace(5, TimeUnit.DAYS));
    }

    @Test
    public void unDiaSeDiceEnSingular() {
        // "hace 1 días" es justo lo que delata un plural mal resuelto.
        assertEquals("hace 1 día", hace(24, TimeUnit.HOURS));
        assertEquals("hace 1 día", hace(47, TimeUnit.HOURS));
    }

    @Test
    public void seTruncaHaciaAbajoYNoSeRedondea() {
        // Hora y media son "hace 1 h", no "hace 2 h": exagerar la frescura del dato
        // es justo el error que este aviso trata de evitar.
        assertEquals("hace 1 h", hace(90, TimeUnit.MINUTES));
    }

    @Test
    public void unInstanteEnElFuturoNoDaNegativos() {
        // Pasa con el reloj del movil mal puesto o la zona horaria cambiada; decir
        // "hace -3 min" seria peor que no decir nada concreto.
        String texto = TiempoRelativo.describir(
                AHORA + TimeUnit.HOURS.toMillis(3), AHORA, PLANTILLA);
        assertEquals("hace un momento", texto);
    }
}
