package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * La unidad llega como texto desde el servidor y hay productos anteriores a que
 * este campo existiera. Un fallo aquí dejaría productos sin unidad o, peor, con
 * una equivocada: «8 kilos» donde son 8 cajas es un pedido mal hecho.
 */
public class UnidadMedidaTest {

    @Test
    public void seReconoceElCodigoGuardado() {
        assertEquals(UnidadMedida.CAJA, UnidadMedida.desde("CAJA"));
        assertEquals(UnidadMedida.KILO, UnidadMedida.desde("KILO"));
        assertEquals(UnidadMedida.METRO, UnidadMedida.desde("METRO"));
    }

    @Test
    public void noImportanMayusculasNiEspacios() {
        // El campo se puede tocar a mano en la base de datos.
        assertEquals(UnidadMedida.CAJA, UnidadMedida.desde("caja"));
        assertEquals(UnidadMedida.CAJA, UnidadMedida.desde("Caja"));
        assertEquals(UnidadMedida.CAJA, UnidadMedida.desde("  CAJA  "));
    }

    @Test
    public void losProductosAnterioresSonPiezas() {
        // Se crearon antes de que existiera el campo y lo traen vacío.
        assertEquals(UnidadMedida.PIEZA, UnidadMedida.desde(null));
        assertEquals(UnidadMedida.PIEZA, UnidadMedida.desde(""));
        assertEquals(UnidadMedida.PIEZA, UnidadMedida.desde("   "));
    }

    @Test
    public void unCodigoDesconocidoNoDejaAlProductoSinUnidad() {
        // Puede venir de una versión más nueva de la app o de un dato mal tocado;
        // devolver null aquí obligaría a comprobarlo en cada sitio que lo pinta.
        assertEquals(UnidadMedida.PIEZA, UnidadMedida.desde("TONELADA"));
        assertEquals(UnidadMedida.PIEZA, UnidadMedida.desde("???"));
    }

    @Test
    public void elCodigoQueViajaEsElDelEnum() {
        for (UnidadMedida unidad : UnidadMedida.values()) {
            assertEquals(unidad, UnidadMedida.desde(unidad.codigo()));
        }
    }
}
