package araiza.david.tuinventariomovil.data.model;

import java.util.Comparator;

/** Criterios de ordenación del listado, con su comparador asociado. */
public enum OrdenProducto {

    RECIENTES(comparandoPorId(false)),
    ANTIGUOS(comparandoPorId(true)),
    PRECIO_ASC(Comparator.comparingDouble(Producto::getPrecio)),
    PRECIO_DESC(Comparator.comparingDouble(Producto::getPrecio).reversed()),
    NOMBRE_AZ(Comparator.comparing(Producto::getNombre, String.CASE_INSENSITIVE_ORDER)),
    /** Lo que hay que reponer antes aparece primero. */
    STOCK_ASC(Comparator.comparingInt(Producto::getStock)),
    /**
     * Donde esta parado el dinero: precio por unidades en existencia.
     *
     * No coincide con ordenar por precio ni por stock; un articulo barato del que
     * hay doscientos puede pesar mas que uno caro del que queda uno.
     */
    VALOR_DESC(Comparator.comparingDouble(OrdenProducto::valorEnExistencias).reversed());

    private final Comparator<Producto> comparador;

    OrdenProducto(Comparator<Producto> comparador) {
        this.comparador = comparador;
    }

    public Comparator<Producto> comparador() {
        return comparador;
    }

    private static double valorEnExistencias(Producto producto) {
        return producto.getPrecio() * Math.max(0, producto.getStock());
    }

    private static Comparator<Producto> comparandoPorId(boolean ascendente) {
        Comparator<Producto> porId =
                Comparator.comparingInt(p -> p.getId() != null ? p.getId() : 0);
        return ascendente ? porId : porId.reversed();
    }
}
