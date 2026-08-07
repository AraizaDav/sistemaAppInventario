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
    STOCK_ASC(Comparator.comparingInt(Producto::getStock));

    private final Comparator<Producto> comparador;

    OrdenProducto(Comparator<Producto> comparador) {
        this.comparador = comparador;
    }

    public Comparator<Producto> comparador() {
        return comparador;
    }

    private static Comparator<Producto> comparandoPorId(boolean ascendente) {
        Comparator<Producto> porId =
                Comparator.comparingInt(p -> p.getId() != null ? p.getId() : 0);
        return ascendente ? porId : porId.reversed();
    }
}
