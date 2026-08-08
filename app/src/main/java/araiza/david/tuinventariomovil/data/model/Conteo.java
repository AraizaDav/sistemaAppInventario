package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Recuento físico en curso.
 *
 * Lleva la cuenta de lo que se va escaneando y la compara con lo que dice el
 * inventario. El escáner suma de uno en uno porque así es como se cuenta de verdad:
 * se va pasando producto por producto sin apartar la vista del estante.
 *
 * Es lógica pura y mutable a propósito: vive en el ViewModel durante el conteo y
 * emite copias inmutables para pintarlas.
 */
public final class Conteo {

    /**
     * Claveado por id y en orden de escaneo. Al volver a pasar un producto ya
     * contado se reinserta, para que salte al principio de la lista y se vea que
     * el escaneo surtió efecto.
     */
    private final Map<Integer, Linea> lineas = new LinkedHashMap<>();

    /** Suma unidades a un producto, dándolo de alta en el conteo si es la primera vez. */
    public void sumar(@NonNull Producto producto, int cantidad) {
        Integer id = producto.getId();
        if (id == null) return;

        Linea previa = lineas.remove(id);
        int total = (previa != null ? previa.contado() : 0) + cantidad;
        lineas.put(id, new Linea(producto, Math.max(0, total)));
    }

    /** Escribe directamente el total contado, para corregir un error de tecleo. */
    public void fijar(@NonNull Producto producto, int cantidad) {
        Integer id = producto.getId();
        if (id == null) return;
        lineas.put(id, new Linea(producto, Math.max(0, cantidad)));
    }

    public void quitar(@Nullable Integer id) {
        if (id != null) lineas.remove(id);
    }

    public void vaciar() {
        lineas.clear();
    }

    /**
     * Rehace un recuento guardado.
     *
     * Las lineas llegan en el orden en que se escanearon; se reinsertan igual para
     * que al reanudar la pantalla se vea como se dejo.
     */
    public void restaurar(@NonNull List<Linea> guardadas) {
        lineas.clear();
        for (Linea linea : guardadas) {
            Integer id = linea.producto().getId();
            if (id != null) lineas.put(id, linea);
        }
    }

    /** Lo contado en orden de escaneo, para guardarlo tal cual. */
    public List<Linea> enOrdenDeGuardado() {
        return Collections.unmodifiableList(new ArrayList<>(lineas.values()));
    }

    public boolean vacio() {
        return lineas.isEmpty();
    }

    @Nullable
    public Linea linea(@Nullable Integer id) {
        return id != null ? lineas.get(id) : null;
    }

    /** Lo contado, con lo último escaneado arriba. */
    public List<Linea> enOrdenDeEscaneo() {
        List<Linea> copia = new ArrayList<>(lineas.values());
        Collections.reverse(copia);
        return Collections.unmodifiableList(copia);
    }

    /** Cuántos productos distintos se han pasado. */
    public int productos() {
        return lineas.size();
    }

    /** Suma de todas las unidades contadas. */
    public int unidades() {
        int total = 0;
        for (Linea linea : lineas.values()) {
            total += linea.contado();
        }
        return total;
    }

    /**
     * Solo lo que no cuadra: es lo único que hay que escribir en el servidor.
     * Un producto contado y que coincide no genera ninguna escritura.
     */
    public List<Linea> descuadres() {
        List<Linea> diferentes = new ArrayList<>();
        for (Linea linea : lineas.values()) {
            if (linea.diferencia() != 0) diferentes.add(linea);
        }
        return Collections.unmodifiableList(diferentes);
    }

    /** Una línea del recuento: qué producto y cuántos se contaron. */
    public static final class Linea {

        private final Producto producto;
        private final int contado;

        public Linea(@NonNull Producto producto, int contado) {
            this.producto = producto;
            this.contado = contado;
        }

        public Producto producto() {
            return producto;
        }

        public int contado() {
            return contado;
        }

        /** Lo que el inventario creía tener. */
        public int registrado() {
            return producto.getStock();
        }

        /** Positivo si sobra mercancía respecto al inventario, negativo si falta. */
        public int diferencia() {
            return contado - registrado();
        }

        public boolean cuadra() {
            return diferencia() == 0;
        }
    }
}
