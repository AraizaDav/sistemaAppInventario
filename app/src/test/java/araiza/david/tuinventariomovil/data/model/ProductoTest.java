package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProductoTest {

    private static Producto producto(int stock, boolean tieneImagen, String imagenVersion,
                                     String rowVersion) {
        return new Producto(1, "Cinta", 12.0, stock, "d", "c",
                false, tieneImagen, imagenVersion, rowVersion);
    }

    @Test
    public void losCamposNulosSeDevuelvenComoCadenaVacia() {
        // Es el caso real: el backend omite descripcion o codigo en algunos productos.
        Producto sinDatos = new Producto();
        assertEquals("", sinDatos.getNombre());
        assertEquals("", sinDatos.getDescripcion());
        assertEquals("", sinDatos.getCodigo());
        assertEquals("", sinDatos.getImagenVersion());
        assertEquals("", sinDatos.getRowVersion());
    }

    @Test
    public void dosProductosConLosMismosDatosSonIguales() {
        Producto uno = producto(3, true, "v1", "r1");
        Producto otro = producto(3, true, "v1", "r1");
        assertEquals(uno, otro);
        assertEquals(uno.hashCode(), otro.hashCode());
    }

    @Test
    public void unCambioDeStockRompeLaIgualdad() {
        assertNotEquals(producto(3, true, "v1", "r1"), producto(4, true, "v1", "r1"));
    }

    @Test
    public void cambiarLaFotoRompeLaIgualdad() {
        assertNotEquals(producto(3, true, "v1", "r1"), producto(3, true, "v2", "r1"));
    }

    @Test
    public void laVersionDeFilaNoCuentaParaLaIgualdad() {
        // Sube en cada escritura aunque se guarden los mismos valores. Si contara,
        // la pantalla avisaria de un cambio que el usuario no puede ver.
        assertEquals(producto(3, true, "v1", "r1"), producto(3, true, "v1", "r9"));
    }

    @Test
    public void laClaveDeImagenDistingueVersionesDistintas() {
        Producto antes = producto(1, true, "aaa", "r1");
        Producto despues = producto(1, true, "bbb", "r1");
        assertNotEquals(antes.claveImagen(), despues.claveImagen());
        assertTrue(antes.claveImagen().startsWith("1:"));
    }

    @Test
    public void unProductoSinFotoNoInventaVersion() {
        Producto sinFoto = producto(1, false, null, "r1");
        assertEquals("", sinFoto.getImagenVersion());
        assertEquals("1:", sinFoto.claveImagen());
    }
}
