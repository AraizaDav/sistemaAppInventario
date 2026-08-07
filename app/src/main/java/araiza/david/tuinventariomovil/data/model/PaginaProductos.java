package araiza.david.tuinventariomovil.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** Un trozo del listado del servidor, con lo necesario para saber si faltan más. */
public final class PaginaProductos {

    @SerializedName("items")
    private List<Producto> items;

    @SerializedName("pagina")
    private int pagina;

    @SerializedName("tamano")
    private int tamano;

    @SerializedName("total")
    private int total;

    @SerializedName("totalPaginas")
    private int totalPaginas;

    /** Requerido por Gson. */
    public PaginaProductos() {
    }

    public List<Producto> items() {
        return items != null ? items : Collections.emptyList();
    }

    public int pagina() {
        return pagina;
    }

    public int total() {
        return total;
    }

    public boolean hayMas() {
        return pagina < totalPaginas;
    }
}
