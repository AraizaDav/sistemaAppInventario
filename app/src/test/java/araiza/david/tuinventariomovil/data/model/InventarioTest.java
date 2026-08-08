package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

/**
 * Borrar un inventario exige que esté vacío, y esa comprobación se hace en la app
 * antes de molestar al servidor. Contar mal aquí llevaría a intentar borrar uno con
 * productos —o a impedir borrar uno que sí está vacío.
 */
public class InventarioTest {

    private static final Gson GSON = new Gson();

    private static Inventario leer(String json) {
        return GSON.fromJson(json, Inventario.class);
    }

    @Test
    public void unInventarioReciennCreadoEstaVacio() {
        assertTrue(leer("{\"id\":2,\"nombre\":\"Bodega\",\"productos\":0,\"enPapelera\":0}")
                .vacio());
    }

    @Test
    public void conProductosActivosNoEstaVacio() {
        assertFalse(leer("{\"id\":1,\"nombre\":\"Mi inventario\",\"productos\":7,\"enPapelera\":0}")
                .vacio());
    }

    @Test
    public void soloConLaPapeleraTampocoEstaVacio() {
        // La papelera sigue conteniendo productos: el servidor rechazaria el borrado
        // y la app quedaria como si mintiera.
        assertFalse(leer("{\"id\":1,\"nombre\":\"Mi inventario\",\"productos\":0,\"enPapelera\":3}")
                .vacio());
    }

    @Test
    public void seLeenLosCamposDelServidor() {
        Inventario inventario = leer("{\"id\":5,\"nombre\":\"Taller\","
                + "\"fechaCreacion\":\"2026-08-08T18:20:22\",\"productos\":12,\"enPapelera\":1}");

        assertEquals(5, inventario.getId());
        assertEquals("Taller", inventario.getNombre());
        assertEquals(12, inventario.getProductos());
        assertEquals(1, inventario.getEnPapelera());
    }

    @Test
    public void unNombreAusenteNoRompeLaLista() {
        // Pintar "null" en la lista de inventarios seria peor que dejarlo en blanco.
        assertEquals("", leer("{\"id\":1}").getNombre());
    }
}
