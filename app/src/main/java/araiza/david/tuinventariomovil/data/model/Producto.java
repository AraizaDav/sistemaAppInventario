package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Producto del inventario. Es inmutable a propósito: las listas se comparten entre
 * el repositorio, el adaptador y DiffUtil, y un objeto mutable ahí produce diffs
 * incorrectos y datos que cambian bajo los pies del RecyclerView.
 *
 * La foto ya no viaja aquí. Antes cada producto arrastraba su imagen en Base64
 * dentro del JSON, así que listar el inventario descargaba megabytes aunque no
 * hubiera cambiado ninguna foto. Ahora solo se sabe si existe y qué versión tiene,
 * y los bytes se piden aparte —y se cachean— cuando de verdad hacen falta.
 */
public final class Producto {

    @SerializedName("id")
    private Integer id;

    @SerializedName("inventarioId")
    private int inventarioId;

    @SerializedName("nombre")
    private String nombre;

    @SerializedName("precio")
    private double precio;

    @SerializedName("stock")
    private int stock;

    @SerializedName("descripcion")
    private String descripcion;

    @SerializedName("codigo")
    private String codigo;

    /** Código de la unidad en la que se cuenta; vacío significa piezas. */
    @SerializedName("unidad")
    private String unidad;

    @SerializedName("enPapelera")
    private boolean enPapelera;

    @SerializedName("tieneImagen")
    private boolean tieneImagen;

    /** Huella del contenido de la foto; sirve de clave de caché. */
    @SerializedName("imagenVersion")
    private String imagenVersion;

    /** Versión de la fila en el servidor, para detectar ediciones simultáneas. */
    @SerializedName("rowVersion")
    private String rowVersion;

    /** Requerido por Gson. */
    public Producto() {
    }

    public Producto(@Nullable Integer id, String nombre, double precio, int stock,
                    String descripcion, String codigo, boolean enPapelera,
                    boolean tieneImagen, @Nullable String imagenVersion,
                    @Nullable String rowVersion) {
        this(id, nombre, precio, stock, descripcion, codigo, null, enPapelera,
                tieneImagen, imagenVersion, rowVersion);
    }

    public Producto(@Nullable Integer id, String nombre, double precio, int stock,
                    String descripcion, String codigo, @Nullable String unidad,
                    boolean enPapelera, boolean tieneImagen,
                    @Nullable String imagenVersion, @Nullable String rowVersion) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.codigo = codigo;
        this.unidad = unidad;
        this.enPapelera = enPapelera;
        this.tieneImagen = tieneImagen;
        this.imagenVersion = imagenVersion;
        this.rowVersion = rowVersion;
    }

    @Nullable
    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre != null ? nombre : "";
    }

    public double getPrecio() {
        return precio;
    }

    public int getStock() {
        return stock;
    }

    public String getDescripcion() {
        return descripcion != null ? descripcion : "";
    }

    public String getCodigo() {
        return codigo != null ? codigo : "";
    }

    /** Inventario al que pertenece. */
    public int getInventarioId() {
        return inventarioId;
    }

    public boolean isEnPapelera() {
        return enPapelera;
    }

    /** Código crudo de la unidad, tal como lo devuelve el servidor. */
    public String getUnidad() {
        return unidad != null ? unidad : "";
    }

    /** La unidad ya interpretada; piezas si el producto no la tiene declarada. */
    public UnidadMedida unidadMedida() {
        return UnidadMedida.desde(unidad);
    }

    public boolean tieneImagen() {
        return tieneImagen;
    }

    public String getImagenVersion() {
        return imagenVersion != null ? imagenVersion : "";
    }

    public String getRowVersion() {
        return rowVersion != null ? rowVersion : "";
    }

    /**
     * Clave estable para la caché de imágenes: mientras la foto no cambie, la clave
     * tampoco, y Glide la sirve de disco sin volver a pedirla al servidor.
     */
    public String claveImagen() {
        return (id != null ? id : -1) + ":" + getImagenVersion();
    }

    /**
     * Compara lo que el usuario ve. {@code rowVersion} queda fuera a propósito:
     * cambia en cada escritura aunque se guarden los mismos valores, y aquí eso
     * dispararía un aviso de «este producto acaba de cambiar» sin que cambiara nada.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Producto)) return false;
        Producto otro = (Producto) o;
        return Double.compare(precio, otro.precio) == 0
                && stock == otro.stock
                && enPapelera == otro.enPapelera
                && tieneImagen == otro.tieneImagen
                && Objects.equals(id, otro.id)
                && getNombre().equals(otro.getNombre())
                && getDescripcion().equals(otro.getDescripcion())
                && getCodigo().equals(otro.getCodigo())
                && unidadMedida() == otro.unidadMedida()
                && getImagenVersion().equals(otro.getImagenVersion());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, getNombre(), precio, stock, getDescripcion(), getCodigo(),
                unidadMedida(), enPapelera, tieneImagen, getImagenVersion());
    }

    @Override
    public String toString() {
        return "Producto{id=" + id + ", nombre='" + nombre + "', codigo='" + codigo + "'}";
    }
}
