package araiza.david.tuinventariomovil.data.model;

/** Subconjunto del inventario que se muestra segun las existencias. */
public enum FiltroStock {

    TODOS,
    /** Queda poco: por debajo del umbral configurado, pero aun hay. */
    BAJO,
    /** Sin existencias. */
    AGOTADO;

    public boolean admite(Producto producto, int umbralBajo) {
        switch (this) {
            case BAJO:
                return producto.getStock() > 0 && producto.getStock() <= umbralBajo;
            case AGOTADO:
                return producto.getStock() <= 0;
            case TODOS:
            default:
                return true;
        }
    }
}
