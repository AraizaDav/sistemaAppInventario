package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class OrdenProductoTest {

    private static Producto producto(Integer id, String nombre, double precio) {
        return new Producto(id, nombre, precio, 0, "", "", false, false, "", "");
    }

    private static List<Producto> ordenar(OrdenProducto orden, List<Producto> entrada) {
        List<Producto> copia = new ArrayList<>(entrada);
        Collections.sort(copia, orden.comparador());
        return copia;
    }

    private final List<Producto> muestra = Arrays.asList(
            producto(2, "Bolígrafo", 15.50),
            producto(1, "Cuaderno", 45.00),
            producto(3, "agenda", 30.00));

    @Test
    public void recientesOrdenaPorIdDescendente() {
        List<Producto> resultado = ordenar(OrdenProducto.RECIENTES, muestra);
        assertEquals(Integer.valueOf(3), resultado.get(0).getId());
        assertEquals(Integer.valueOf(1), resultado.get(2).getId());
    }

    @Test
    public void antiguosOrdenaPorIdAscendente() {
        List<Producto> resultado = ordenar(OrdenProducto.ANTIGUOS, muestra);
        assertEquals(Integer.valueOf(1), resultado.get(0).getId());
        assertEquals(Integer.valueOf(3), resultado.get(2).getId());
    }

    @Test
    public void precioAscendenteEmpiezaPorElMasBarato() {
        List<Producto> resultado = ordenar(OrdenProducto.PRECIO_ASC, muestra);
        assertEquals(15.50, resultado.get(0).getPrecio(), 0.001);
        assertEquals(45.00, resultado.get(2).getPrecio(), 0.001);
    }

    @Test
    public void precioDescendenteEmpiezaPorElMasCaro() {
        List<Producto> resultado = ordenar(OrdenProducto.PRECIO_DESC, muestra);
        assertEquals(45.00, resultado.get(0).getPrecio(), 0.001);
    }

    @Test
    public void nombreAzIgnoraMayusculas() {
        List<Producto> resultado = ordenar(OrdenProducto.NOMBRE_AZ, muestra);
        assertEquals("agenda", resultado.get(0).getNombre());
        assertEquals("Bolígrafo", resultado.get(1).getNombre());
        assertEquals("Cuaderno", resultado.get(2).getNombre());
    }

    @Test
    public void productoSinIdNoRompeElOrden() {
        List<Producto> conNulo = new ArrayList<>(muestra);
        conNulo.add(producto(null, "Sin id", 1.0));
        assertEquals(4, ordenar(OrdenProducto.RECIENTES, conNulo).size());
    }
}
