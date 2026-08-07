package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

/**
 * El listado ahora llega paginado y el repositorio decide si pedir otra página
 * mirando {@link PaginaProductos#hayMas()}. Equivocarse ahí significa o perder
 * productos en silencio o entrar en un bucle de peticiones.
 */
public class PaginaProductosTest {

    private static final Gson GSON = new Gson();

    private static PaginaProductos leer(String json) {
        return GSON.fromJson(json, PaginaProductos.class);
    }

    @Test
    public void conVariasPaginasPideLaSiguiente() {
        PaginaProductos primera = leer("{\"items\":[],\"pagina\":1,\"tamano\":200,"
                + "\"total\":450,\"totalPaginas\":3}");
        assertTrue(primera.hayMas());
    }

    @Test
    public void laUltimaPaginaCierraLaDescarga() {
        PaginaProductos ultima = leer("{\"items\":[],\"pagina\":3,\"tamano\":200,"
                + "\"total\":450,\"totalPaginas\":3}");
        assertFalse(ultima.hayMas());
    }

    @Test
    public void unInventarioVacioNoPideNadaMas() {
        // Con cero productos el servidor manda totalPaginas 0; si se comparara con
        // 1 en lugar de con la pagina actual, aqui se pediria una pagina de mas.
        PaginaProductos vacia = leer("{\"items\":[],\"pagina\":1,\"tamano\":200,"
                + "\"total\":0,\"totalPaginas\":0}");
        assertFalse(vacia.hayMas());
        assertEquals(0, vacia.total());
        assertTrue(vacia.items().isEmpty());
    }

    @Test
    public void unCuerpoSinItemsNoRevienta() {
        // Gson deja el campo a null si el JSON no lo trae.
        PaginaProductos sinLista = leer("{\"pagina\":1,\"total\":0,\"totalPaginas\":0}");
        assertTrue(sinLista.items().isEmpty());
    }

    @Test
    public void seLeenLosProductosDelCuerpo() {
        PaginaProductos pagina = leer("{\"items\":[{\"id\":5,\"nombre\":\"Cinta\","
                + "\"precio\":12.5,\"stock\":3,\"enPapelera\":false,\"tieneImagen\":true,"
                + "\"imagenVersion\":\"abc\",\"rowVersion\":\"AAAB\"}],"
                + "\"pagina\":1,\"tamano\":200,\"total\":1,\"totalPaginas\":1}");

        assertEquals(1, pagina.items().size());
        Producto producto = pagina.items().get(0);
        assertEquals(Integer.valueOf(5), producto.getId());
        assertTrue(producto.tieneImagen());
        assertEquals("abc", producto.getImagenVersion());
        // El backend omite descripcion y codigo cuando vienen vacios.
        assertEquals("", producto.getDescripcion());
    }
}
