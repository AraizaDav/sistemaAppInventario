package araiza.david.tuinventariomovil.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/**
 * Un recuento mal calculado corrige el inventario con cifras equivocadas, que es
 * peor que no haberlo contado: deja el descuadre y además le da credibilidad.
 */
public class ConteoTest {

    private static Producto producto(int id, String nombre, int stockRegistrado) {
        return new Producto(id, nombre, 10.0, stockRegistrado, "", "COD" + id,
                false, false, "", "");
    }

    @Test
    public void cadaEscaneoSumaUnaUnidad() {
        Conteo conteo = new Conteo();
        Producto lapiz = producto(1, "Lápiz", 24);

        conteo.sumar(lapiz, 1);
        conteo.sumar(lapiz, 1);
        conteo.sumar(lapiz, 1);

        assertEquals(3, conteo.linea(1).contado());
        assertEquals(1, conteo.productos());
        assertEquals(3, conteo.unidades());
    }

    @Test
    public void loUltimoEscaneadoQuedaArriba() {
        // Al reescanear algo ya contado tiene que verse que surtió efecto, y eso
        // solo se nota si salta al principio de la lista.
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "Primero", 0), 1);
        conteo.sumar(producto(2, "Segundo", 0), 1);
        conteo.sumar(producto(1, "Primero", 0), 1);

        List<Conteo.Linea> orden = conteo.enOrdenDeEscaneo();
        assertEquals("Primero", orden.get(0).producto().getNombre());
        assertEquals(2, orden.get(0).contado());
    }

    @Test
    public void laDiferenciaComparaConLoRegistrado() {
        Conteo conteo = new Conteo();
        Producto lapiz = producto(1, "Lápiz", 24);
        conteo.sumar(lapiz, 29);

        Conteo.Linea linea = conteo.linea(1);
        assertEquals(24, linea.registrado());
        assertEquals(5, linea.diferencia());
        assertFalse(linea.cuadra());
    }

    @Test
    public void contarMenosDaDiferenciaNegativa() {
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "Lápiz", 24), 20);
        assertEquals(-4, conteo.linea(1).diferencia());
    }

    @Test
    public void soloSeEscribeLoQueNoCuadra() {
        // Es la clave de la pantalla: contar cien productos que coinciden no puede
        // provocar cien escrituras en el servidor.
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "Cuadra", 5), 5);
        conteo.sumar(producto(2, "Sobra", 5), 8);
        conteo.sumar(producto(3, "Falta", 5), 2);

        List<Conteo.Linea> descuadres = conteo.descuadres();

        assertEquals(2, descuadres.size());
        assertTrue(descuadres.stream().noneMatch(l -> l.producto().getNombre().equals("Cuadra")));
    }

    @Test
    public void fijarSustituyeElTotalContado() {
        Conteo conteo = new Conteo();
        Producto lapiz = producto(1, "Lápiz", 24);
        conteo.sumar(lapiz, 7);
        conteo.fijar(lapiz, 30);

        assertEquals(30, conteo.linea(1).contado());
    }

    @Test
    public void contarCeroEsUnResultadoValido() {
        // No queda ninguno en el estante: hay que poder registrarlo, y el descuadre
        // contra las cinco unidades que decía el inventario es justo el hallazgo.
        Conteo conteo = new Conteo();
        Producto lapiz = producto(1, "Lápiz", 5);
        conteo.fijar(lapiz, 0);

        assertEquals(0, conteo.linea(1).contado());
        assertEquals(-5, conteo.linea(1).diferencia());
        assertEquals(1, conteo.descuadres().size());
    }

    @Test
    public void restarDeMasNoBajaDeCero() {
        Conteo conteo = new Conteo();
        Producto lapiz = producto(1, "Lápiz", 24);
        conteo.sumar(lapiz, 2);
        conteo.sumar(lapiz, -5);

        assertEquals(0, conteo.linea(1).contado());
    }

    @Test
    public void quitarSacaElProductoDelConteo() {
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "Lápiz", 24), 3);
        conteo.quitar(1);

        assertNull(conteo.linea(1));
        assertTrue(conteo.vacio());
    }

    @Test
    public void unProductoSinIdNoEntraEnElConteo() {
        // No se podría escribir en el servidor y ensuciaría el recuento.
        Conteo conteo = new Conteo();
        conteo.sumar(new Producto(null, "Fantasma", 1.0, 1, "", "", false, false, "", ""), 1);
        assertTrue(conteo.vacio());
    }

    @Test
    public void vaciarDejaElConteoLimpio() {
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "A", 1), 1);
        conteo.sumar(producto(2, "B", 1), 1);
        conteo.vaciar();

        assertTrue(conteo.vacio());
        assertEquals(0, conteo.unidades());
        assertTrue(conteo.descuadres().isEmpty());
    }

    // ------------------------------------------------- reanudar un recuento

    @Test
    public void unRecuentoGuardadoSeRehaceIgual() {
        Conteo original = new Conteo();
        original.sumar(producto(1, "Primero", 10), 3);
        original.sumar(producto(2, "Segundo", 20), 7);

        Conteo recuperado = new Conteo();
        recuperado.restaurar(original.enOrdenDeGuardado());

        assertEquals(2, recuperado.productos());
        assertEquals(3, recuperado.linea(1).contado());
        assertEquals(7, recuperado.linea(2).contado());
    }

    @Test
    public void alReanudarSeConservaElOrdenDeEscaneo() {
        // Lo ultimo contado debe seguir apareciendo arriba tras retomar.
        Conteo original = new Conteo();
        original.sumar(producto(1, "Primero", 0), 1);
        original.sumar(producto(2, "Segundo", 0), 1);
        original.sumar(producto(3, "Tercero", 0), 1);

        Conteo recuperado = new Conteo();
        recuperado.restaurar(original.enOrdenDeGuardado());

        List<Conteo.Linea> orden = recuperado.enOrdenDeEscaneo();
        assertEquals("Tercero", orden.get(0).producto().getNombre());
        assertEquals("Primero", orden.get(2).producto().getNombre());
    }

    @Test
    public void restaurarSustituyeLoQueHubiera() {
        // Al reanudar no puede quedar mezclado con un conteo previo en memoria.
        Conteo conteo = new Conteo();
        conteo.sumar(producto(9, "Viejo", 1), 5);

        Conteo otro = new Conteo();
        otro.sumar(producto(1, "Nuevo", 1), 2);
        conteo.restaurar(otro.enOrdenDeGuardado());

        assertNull(conteo.linea(9));
        assertEquals(1, conteo.productos());
    }

    @Test
    public void restaurarUnConteoVacioLoDejaVacio() {
        Conteo conteo = new Conteo();
        conteo.sumar(producto(1, "Algo", 1), 1);
        conteo.restaurar(new Conteo().enOrdenDeGuardado());

        assertTrue(conteo.vacio());
    }
}
