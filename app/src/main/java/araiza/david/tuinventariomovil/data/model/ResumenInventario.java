package araiza.david.tuinventariomovil.data.model;

import java.util.List;

/** Cifras agregadas del inventario que se muestran sobre el listado. */
public final class ResumenInventario {

    public static final ResumenInventario VACIO = new ResumenInventario(0, 0, 0, 0, 0);

    private final int totalProductos;
    private final int unidadesTotales;
    private final int conStockBajo;
    private final int agotados;
    private final double valorTotal;

    private ResumenInventario(int totalProductos, int unidadesTotales, int conStockBajo,
                              int agotados, double valorTotal) {
        this.totalProductos = totalProductos;
        this.unidadesTotales = unidadesTotales;
        this.conStockBajo = conStockBajo;
        this.agotados = agotados;
        this.valorTotal = valorTotal;
    }

    public static ResumenInventario calcular(List<Producto> productos, int umbralBajo) {
        int unidades = 0;
        int bajos = 0;
        int agotados = 0;
        double valor = 0;

        for (Producto p : productos) {
            int stock = p.getStock();
            unidades += Math.max(0, stock);
            valor += p.getPrecio() * Math.max(0, stock);

            if (stock <= 0) {
                agotados++;
            } else if (stock <= umbralBajo) {
                bajos++;
            }
        }
        return new ResumenInventario(productos.size(), unidades, bajos, agotados, valor);
    }

    public int totalProductos() {
        return totalProductos;
    }

    public int unidadesTotales() {
        return unidadesTotales;
    }

    public int conStockBajo() {
        return conStockBajo;
    }

    public int agotados() {
        return agotados;
    }

    /** Suma de precio por unidades en existencia. */
    public double valorTotal() {
        return valorTotal;
    }
}
