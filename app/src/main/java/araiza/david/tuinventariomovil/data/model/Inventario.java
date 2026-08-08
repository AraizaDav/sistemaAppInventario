package araiza.david.tuinventariomovil.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Un inventario independiente, con su propio catálogo de productos.
 *
 * Permite llevar por separado negocios, almacenes o temporadas sin que se mezclen.
 * Cada producto pertenece a uno y solo uno.
 */
public final class Inventario {

    @SerializedName("id")
    private int id;

    @SerializedName("nombre")
    private String nombre;

    @SerializedName("fechaCreacion")
    private String fechaCreacion;

    @SerializedName("productos")
    private int productos;

    @SerializedName("enPapelera")
    private int enPapelera;

    /** Requerido por Gson. */
    public Inventario() {
    }

    public Inventario(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre != null ? nombre : "";
    }

    public String getFechaCreacion() {
        return fechaCreacion != null ? fechaCreacion : "";
    }

    /** Productos activos, sin contar los de la papelera. */
    public int getProductos() {
        return productos;
    }

    public int getEnPapelera() {
        return enPapelera;
    }

    /** Un inventario recién creado, o vaciado por completo. */
    public boolean vacio() {
        return productos == 0 && enPapelera == 0;
    }
}
