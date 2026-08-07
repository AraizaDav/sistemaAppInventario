package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ResumenInventarioTest {

    private static Producto conStock(int stock, double precio) {
        return new Producto(1, "P", precio, stock, "", "", false, false, "", "");
    }

    private final List<Producto> muestra = Arrays.asList(
            conStock(10, 100.0),
            conStock(3, 50.0),
            conStock(0, 20.0));

    @Test
    public void sumaUnidadesYValorDeLoQueHayEnExistencia() {
        ResumenInventario resumen = ResumenInventario.calcular(muestra, 5);
        assertEquals(3, resumen.totalProductos());
        assertEquals(13, resumen.unidadesTotales());
        assertEquals(10 * 100.0 + 3 * 50.0, resumen.valorTotal(), 0.001);
    }

    @Test
    public void agotadoYStockBajoSonCategoriasDistintas() {
        ResumenInventario resumen = ResumenInventario.calcular(muestra, 5);
        assertEquals(1, resumen.conStockBajo());
        assertEquals(1, resumen.agotados());
    }

    @Test
    public void elUmbralDecideQueCuentaComoStockBajo() {
        assertEquals(0, ResumenInventario.calcular(muestra, 1).conStockBajo());
        assertEquals(2, ResumenInventario.calcular(muestra, 10).conStockBajo());
    }

    @Test
    public void unStockNegativoNoRestaDelValorTotal() {
        // Un backend inconsistente podria devolver existencias negativas.
        List<Producto> negativo = Collections.singletonList(conStock(-5, 100.0));
        ResumenInventario resumen = ResumenInventario.calcular(negativo, 5);
        assertEquals(0, resumen.unidadesTotales());
        assertEquals(0.0, resumen.valorTotal(), 0.001);
        assertEquals(1, resumen.agotados());
    }

    @Test
    public void inventarioVacioDaCerosSinFallar() {
        ResumenInventario resumen = ResumenInventario.calcular(Collections.emptyList(), 5);
        assertEquals(0, resumen.totalProductos());
        assertEquals(0.0, resumen.valorTotal(), 0.001);
    }
}
