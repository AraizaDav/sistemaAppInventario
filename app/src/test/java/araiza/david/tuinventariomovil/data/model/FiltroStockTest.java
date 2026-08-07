package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FiltroStockTest {

    private static final int UMBRAL = 5;

    private static Producto conStock(int stock) {
        return new Producto(1, "P", 1.0, stock, "", "", false, false, "", "");
    }

    @Test
    public void todosAceptaCualquierProducto() {
        assertTrue(FiltroStock.TODOS.admite(conStock(0), UMBRAL));
        assertTrue(FiltroStock.TODOS.admite(conStock(999), UMBRAL));
    }

    @Test
    public void bajoExcluyeLoAgotado() {
        // Un producto sin existencias no es "queda poco": es otro problema.
        assertFalse(FiltroStock.BAJO.admite(conStock(0), UMBRAL));
        assertTrue(FiltroStock.BAJO.admite(conStock(1), UMBRAL));
        assertTrue(FiltroStock.BAJO.admite(conStock(UMBRAL), UMBRAL));
        assertFalse(FiltroStock.BAJO.admite(conStock(UMBRAL + 1), UMBRAL));
    }

    @Test
    public void agotadoIncluyeElStockNegativo() {
        assertTrue(FiltroStock.AGOTADO.admite(conStock(0), UMBRAL));
        assertTrue(FiltroStock.AGOTADO.admite(conStock(-2), UMBRAL));
        assertFalse(FiltroStock.AGOTADO.admite(conStock(1), UMBRAL));
    }
}
