package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * El texto de una selección acaba pegado en un chat, así que tiene que leerse solo:
 * si se pierde una línea o el recuento no cuadra con lo listado, quien lo recibe
 * trabaja con datos equivocados.
 */
public class ResumenProductosTest {

    private static final ResumenProductos.Plantilla PLANTILLA =
            new ResumenProductos.Plantilla(
                    "Productos — 07/08/2026\n",
                    "- %1$s | %2$s | %3$d uds",
                    "Total: %1$d productos");

    private static Producto producto(String nombre, double precio, int stock) {
        return new Producto(nombre.hashCode(), nombre, precio, stock, "", "COD",
                false, false, "", "");
    }

    @Test
    public void cadaProductoOcupaUnaLinea() {
        String texto = ResumenProductos.componer(
                Arrays.asList(producto("Lápiz", 15.0, 24), producto("Goma", 8.5, 3)),
                PLANTILLA);

        assertTrue(texto.contains("- Lápiz | "));
        assertTrue(texto.contains("- Goma | "));
        assertEquals(2, contarLineas(texto, "- "));
    }

    @Test
    public void elRecuentoCoincideConLoListado() {
        String texto = ResumenProductos.componer(
                Arrays.asList(producto("A", 1.0, 1), producto("B", 1.0, 1),
                        producto("C", 1.0, 1)),
                PLANTILLA);

        assertTrue(texto.endsWith("Total: 3 productos"));
        assertEquals(3, contarLineas(texto, "- "));
    }

    @Test
    public void llevaElEncabezadoDelante() {
        String texto = ResumenProductos.componer(
                Collections.singletonList(producto("A", 1.0, 1)), PLANTILLA);
        assertTrue(texto.startsWith("Productos — 07/08/2026"));
    }

    @Test
    public void sinProductosNoSeInventaUnRecuento() {
        String texto = ResumenProductos.componer(Collections.emptyList(), PLANTILLA);
        assertFalse(texto.contains("Total:"));
    }

    @Test
    public void unStockNegativoSeMuestraComoCero() {
        // El backend no deberia darlo, pero anunciar "-3 unidades" a un proveedor
        // seria peor que decir cero.
        String texto = ResumenProductos.componer(
                Collections.singletonList(producto("Descuadrado", 1.0, -3)), PLANTILLA);

        assertTrue(texto.contains("0 uds"));
        assertFalse(texto.contains("-3"));
    }

    private static int contarLineas(String texto, String prefijo) {
        int total = 0;
        for (String linea : texto.split("\n")) {
            if (linea.startsWith(prefijo)) total++;
        }
        return total;
    }
}
