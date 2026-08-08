package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * La lista de faltantes acaba en un chat con el proveedor: si se cuela un producto
 * que sí había, o falta uno agotado, el pedido sale mal.
 */
public class ListaFaltantesTest {

    private static final ListaFaltantes.Plantilla PLANTILLA = new ListaFaltantes.Plantilla(
            "Faltantes — 07/08/2026\n",
            "- %1$s: AGOTADO",
            "- %1$s: quedan %2$d",
            "Total: %1$d productos por reponer");

    private static Producto producto(String nombre, int stock) {
        return producto(nombre, stock, false);
    }

    private static Producto producto(String nombre, int stock, boolean enPapelera) {
        return new Producto(nombre.hashCode(), nombre, 10.0, stock, "", "COD",
                enPapelera, false, "", "");
    }

    @Test
    public void soloEntraLoQueEstaEnElUmbralOPorDebajo() {
        List<Producto> inventario = Arrays.asList(
                producto("Sobrado", 50),
                producto("Justo en el umbral", 5),
                producto("Bajo", 2),
                producto("Agotado", 0));

        List<Producto> faltantes = ListaFaltantes.candidatos(inventario, 5);

        assertEquals(3, faltantes.size());
        assertTrue(faltantes.stream().noneMatch(p -> p.getNombre().equals("Sobrado")));
    }

    @Test
    public void loMasUrgenteVaPrimero() {
        List<Producto> inventario = Arrays.asList(
                producto("Bajo", 4),
                producto("Agotado", 0),
                producto("Muy bajo", 1));

        List<Producto> faltantes = ListaFaltantes.candidatos(inventario, 5);

        assertEquals("Agotado", faltantes.get(0).getNombre());
        assertEquals("Muy bajo", faltantes.get(1).getNombre());
        assertEquals("Bajo", faltantes.get(2).getNombre());
    }

    @Test
    public void aIgualStockMandaElNombre() {
        List<Producto> inventario = Arrays.asList(producto("Zeta", 2), producto("Alfa", 2));
        List<Producto> faltantes = ListaFaltantes.candidatos(inventario, 5);
        assertEquals("Alfa", faltantes.get(0).getNombre());
    }

    @Test
    public void loQueEstaEnLaPapeleraNoSeRepone() {
        // Ya se decidio sacarlo del inventario; pedirlo al proveedor seria un error.
        List<Producto> inventario = Arrays.asList(
                producto("Descatalogado", 0, true),
                producto("Vigente", 0));

        List<Producto> faltantes = ListaFaltantes.candidatos(inventario, 5);

        assertEquals(1, faltantes.size());
        assertEquals("Vigente", faltantes.get(0).getNombre());
    }

    @Test
    public void unStockNegativoCuentaComoAgotado() {
        List<Producto> faltantes = ListaFaltantes.candidatos(
                Collections.singletonList(producto("Descuadrado", -3)), 5);
        assertEquals(1, faltantes.size());
    }

    @Test
    public void elMensajeDistingueAgotadoDeBajo() {
        String texto = ListaFaltantes.componer(
                Arrays.asList(producto("Sacapuntas", 0), producto("Lápiz", 3)), PLANTILLA);

        assertTrue(texto.contains("- Sacapuntas: AGOTADO"));
        assertTrue(texto.contains("- Lápiz: quedan 3"));
    }

    @Test
    public void elMensajeLlevaEncabezadoYRecuento() {
        String texto = ListaFaltantes.componer(
                Arrays.asList(producto("A", 0), producto("B", 1)), PLANTILLA);

        assertTrue(texto.startsWith("Faltantes — 07/08/2026"));
        assertTrue(texto.endsWith("Total: 2 productos por reponer"));
    }

    @Test
    public void sinSeleccionNoSeInventaUnRecuento() {
        String texto = ListaFaltantes.componer(Collections.emptyList(), PLANTILLA);
        assertTrue(texto.contains("Faltantes"));
        assertTrue(!texto.contains("Total:"));
    }

    @Test
    public void unUmbralDeCeroDejaSoloLoAgotado() {
        List<Producto> inventario = Arrays.asList(producto("Bajo", 1), producto("Agotado", 0));
        List<Producto> faltantes = ListaFaltantes.candidatos(inventario, 0);

        assertEquals(1, faltantes.size());
        assertEquals("Agotado", faltantes.get(0).getNombre());
    }

    @Test
    public void unInventarioSanoNoDevuelveNada() {
        List<Producto> faltantes = ListaFaltantes.candidatos(
                Arrays.asList(producto("A", 30), producto("B", 12)), 5);
        assertTrue(faltantes.isEmpty());
    }
}
