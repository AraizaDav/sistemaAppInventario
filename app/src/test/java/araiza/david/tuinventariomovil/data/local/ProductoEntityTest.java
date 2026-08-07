package araiza.david.tuinventariomovil.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * La copia local es lo que se ve al abrir la app y lo que queda sin conexión. Si el
 * mapeo pierde un campo por el camino, el fallo se manifiesta como datos que
 * «cambian solos» al reiniciar, que es dificilísimo de diagnosticar en caliente.
 */
public class ProductoEntityTest {

    private static Producto producto() {
        return new Producto(42, "Cinta métrica", 89.5, 12, "5 metros", "750125",
                false, true, "abc123", "AAAAAAAAw1I=");
    }

    @Test
    public void guardarYRecuperarNoPierdeNingunCampo() {
        Producto original = producto();
        Producto recuperado = ProductoEntity.desde(original).aModelo();

        assertEquals(original.getId(), recuperado.getId());
        assertEquals(original.getNombre(), recuperado.getNombre());
        assertEquals(original.getPrecio(), recuperado.getPrecio(), 0.0001);
        assertEquals(original.getStock(), recuperado.getStock());
        assertEquals(original.getDescripcion(), recuperado.getDescripcion());
        assertEquals(original.getCodigo(), recuperado.getCodigo());
        assertEquals(original.isEnPapelera(), recuperado.isEnPapelera());
        assertEquals(original.tieneImagen(), recuperado.tieneImagen());
        assertEquals(original.getImagenVersion(), recuperado.getImagenVersion());
        assertEquals(original.getRowVersion(), recuperado.getRowVersion());

        // equals ignora rowVersion, asi que se comprueba aparte y tambien completo.
        assertEquals(original, recuperado);
    }

    @Test
    public void unProductoSinDatosOpcionalesSobreviveAlViaje() {
        // El backend omite descripcion, codigo e imagen cuando estan vacios: la
        // entidad no admite nulos y tiene que absorberlos sin reventar.
        Producto pelado = new Producto(7, "Sin nada", 1.0, 0, null, null,
                true, false, null, null);
        Producto recuperado = ProductoEntity.desde(pelado).aModelo();

        assertEquals("", recuperado.getDescripcion());
        assertEquals("", recuperado.getCodigo());
        assertEquals("", recuperado.getImagenVersion());
        assertTrue(recuperado.isEnPapelera());
    }

    @Test
    public void losProductosSinIdNoLleganALaBaseLocal() {
        // Un producto sin id no se puede indexar ni volver a pedir al servidor;
        // guardarlo con id 0 pisaria a cualquier otro en la misma situacion.
        List<Producto> mezcla = Arrays.asList(
                producto(),
                new Producto(null, "Aun no guardado", 1.0, 1, "", "", false, false, "", ""));

        List<ProductoEntity> entidades = ProductoEntity.desde(mezcla);

        assertEquals(1, entidades.size());
        assertEquals(42, entidades.get(0).id);
    }

    @Test
    public void laListaConservaElOrden() {
        List<Producto> original = Arrays.asList(
                new Producto(3, "C", 1.0, 1, "", "", false, false, "", ""),
                new Producto(1, "A", 1.0, 1, "", "", false, false, "", ""),
                new Producto(2, "B", 1.0, 1, "", "", false, false, "", ""));

        List<Producto> ida = ProductoEntity.aModelos(ProductoEntity.desde(original));

        assertEquals(original, ida);
    }
}
