package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * El aviso diario se programa con un retraso inicial para que caiga por la mañana.
 * Si ese cálculo saliera cero o negativo, el primer aviso llegaría en el instante
 * de activar el ajuste —posiblemente de madrugada— y los siguientes heredarían esa
 * hora para siempre.
 */
public class AvisoStockHorarioTest {

    /** Minutos que tiene un día. */
    private static final long UN_DIA = 24 * 60;

    @Test
    public void elPrimerAvisoNuncaEsInmediato() {
        long minutos = AvisoStock.minutosHastaElAviso();
        assertTrue("no puede ser inmediato: " + minutos, minutos > 0);
    }

    @Test
    public void elPrimerAvisoCaeDentroDelProximoDia() {
        // Sea cual sea la hora a la que se ejecute la prueba, la siguiente vez que
        // el reloj marque la hora del aviso está a menos de 24 horas.
        long minutos = AvisoStock.minutosHastaElAviso();
        assertTrue("demasiado lejos: " + minutos, minutos <= UN_DIA);
    }
}
