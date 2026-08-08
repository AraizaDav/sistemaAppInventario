package araiza.david.tuinventariomovil.ui;

import static araiza.david.tuinventariomovil.ui.AjusteStockDialog.Calculo;
import static araiza.david.tuinventariomovil.ui.AjusteStockDialog.Modo;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * El ajuste rápido se usa con el escáner en la mano y sin mirar mucho: un error
 * aquí descuadra el inventario en silencio, que es justo lo que la app debe evitar.
 */
public class AjusteStockCalculoTest {

    @Test
    public void unaEntradaSuma() {
        assertEquals(29, Calculo.resultado(24, Modo.ENTRADA, 5));
    }

    @Test
    public void unaSalidaResta() {
        assertEquals(19, Calculo.resultado(24, Modo.SALIDA, 5));
    }

    @Test
    public void fijarIgnoraLoQueHabia() {
        // Es el caso del conteo físico: se escribe lo que hay de verdad.
        assertEquals(5, Calculo.resultado(24, Modo.FIJAR, 5));
    }

    @Test
    public void sacarMasDeLoQueHayNoEsValido() {
        // Casi siempre es un error de tecleo; el diálogo lo marca y no deja guardar.
        assertTrue(Calculo.resultado(3, Modo.SALIDA, 10) < 0);
    }

    @Test
    public void dejarLoJustoEnCeroSiEsValido() {
        // Vaciar la existencia es legítimo: se vendió lo último.
        assertEquals(0, Calculo.resultado(3, Modo.SALIDA, 3));
        assertEquals(0, Calculo.resultado(9, Modo.FIJAR, 0));
    }

    @Test
    public void unaCantidadDeCeroDejaTodoIgual() {
        assertEquals(24, Calculo.resultado(24, Modo.ENTRADA, 0));
        assertEquals(24, Calculo.resultado(24, Modo.SALIDA, 0));
    }

    @Test
    public void unaEntradaDesmesuradaNoDaLaVuelta() {
        // Sumando int con int, un valor enorme desbordaria y una entrada acabaria
        // dejando el stock en negativo.
        assertTrue(Calculo.resultado(Integer.MAX_VALUE, Modo.ENTRADA, 1000) < 0);
    }

    @Test
    public void elCampoVacioCuentaComoCero() {
        assertEquals(0, Calculo.cantidadEscrita(""));
        assertEquals(0, Calculo.cantidadEscrita("   "));
        assertEquals(0, Calculo.cantidadEscrita(null));
    }

    @Test
    public void seIgnoraLoQueNoEsUnNumero() {
        // El campo es numérico, pero un pegado desde el portapapeles se cuela.
        assertEquals(0, Calculo.cantidadEscrita("abc"));
        assertEquals(0, Calculo.cantidadEscrita("99999999999999"));
    }

    @Test
    public void seAceptanEspaciosAlrededor() {
        assertEquals(7, Calculo.cantidadEscrita("  7 "));
    }

    @Test
    public void unStockNegativoDeOrigenNoRompeElCalculo() {
        // El backend no deberia darlo, pero si llegara, fijar sigue siendo la salida.
        assertEquals(10, Calculo.resultado(-3, Modo.FIJAR, 10));
    }
}
