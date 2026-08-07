package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CambiosInventarioTest {

    private static Producto producto(int id, String nombre, int stock) {
        return new Producto(id, nombre, 10.0, stock, "", "COD" + id, false, false, "", "");
    }

    private final List<Producto> antes = Arrays.asList(
            producto(1, "Cinta", 5),
            producto(2, "Cuaderno", 8));

    @Test
    public void sinDiferenciasNoHayNadaQueAvisar() {
        CambiosInventario cambios = CambiosInventario.entre(antes, antes);
        assertFalse(cambios.hayCambios());
        assertEquals(0, cambios.total());
    }

    @Test
    public void detectaUnProductoAnadidoPorOtroUsuario() {
        List<Producto> ahora = Arrays.asList(
                producto(1, "Cinta", 5),
                producto(2, "Cuaderno", 8),
                producto(3, "Lápiz", 20));

        CambiosInventario cambios = CambiosInventario.entre(antes, ahora);
        assertEquals(1, cambios.nuevos().size());
        assertEquals(CambiosInventario.Tipo.NUEVO, cambios.tipoUnico());
        assertNotNull(cambios.unico());
        assertEquals("Lápiz", cambios.unico().getNombre());
    }

    @Test
    public void detectaUnCambioDeStockHechoEnOtroDispositivo() {
        List<Producto> ahora = Arrays.asList(
                producto(1, "Cinta", 2),
                producto(2, "Cuaderno", 8));

        CambiosInventario cambios = CambiosInventario.entre(antes, ahora);
        assertEquals(1, cambios.modificados().size());
        assertEquals(CambiosInventario.Tipo.MODIFICADO, cambios.tipoUnico());
    }

    @Test
    public void detectaUnProductoQueYaNoEsta() {
        List<Producto> ahora = Collections.singletonList(producto(1, "Cinta", 5));

        CambiosInventario cambios = CambiosInventario.entre(antes, ahora);
        assertEquals(1, cambios.eliminados().size());
        assertEquals(CambiosInventario.Tipo.ELIMINADO, cambios.tipoUnico());
        assertEquals("Cuaderno", cambios.unico().getNombre());
    }

    @Test
    public void conVariosCambiosNoSeSeñalaUnoConcreto() {
        List<Producto> ahora = Arrays.asList(
                producto(1, "Cinta", 99),
                producto(3, "Lápiz", 20));

        CambiosInventario cambios = CambiosInventario.entre(antes, ahora);
        assertEquals(3, cambios.total()); // 1 modificado, 1 nuevo, 1 eliminado
        assertEquals(CambiosInventario.Tipo.VARIOS, cambios.tipoUnico());
        assertNull(cambios.unico());
    }

    @Test
    public void unProductoSinIdNoRompeLaComparacion() {
        // El servidor podría devolver un registro incompleto.
        List<Producto> ahora = Arrays.asList(
                producto(1, "Cinta", 5),
                producto(2, "Cuaderno", 8),
                new Producto(null, "Roto", 1.0, 1, "", "", false, false, "", ""));

        CambiosInventario cambios = CambiosInventario.entre(antes, ahora);
        assertFalse(cambios.hayCambios());
    }

    @Test
    public void elPrimerArranqueContraListaVaciaMarcaTodoComoNuevo() {
        CambiosInventario cambios =
                CambiosInventario.entre(Collections.emptyList(), antes);
        assertTrue(cambios.hayCambios());
        assertEquals(2, cambios.nuevos().size());
    }
}
