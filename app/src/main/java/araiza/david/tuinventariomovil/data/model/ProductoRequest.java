package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Lo que se envía al crear o editar un producto.
 *
 * Es un tipo aparte de {@link Producto} porque lo que se manda y lo que se recibe
 * ya no coinciden: la foto sube en Base64 pero baja como URL, y hace falta poder
 * decir «no toques la imagen» sin reenviarla. Antes se mandaba el producto entero,
 * así que cambiar el precio obligaba a resubir la foto completa —o la borraba.
 */
public final class ProductoRequest {

    @SerializedName("nombre")
    private final String nombre;

    @SerializedName("precio")
    private final double precio;

    @SerializedName("stock")
    private final int stock;

    @SerializedName("descripcion")
    private final String descripcion;

    @SerializedName("codigo")
    private final String codigo;

    /** Código de la unidad en la que se cuenta: PIEZA, CAJA, KILO... */
    @SerializedName("unidad")
    private final String unidad;

    /**
     * Inventario en el que se da de alta. Solo cuenta al crear: mover un producto
     * de inventario seria otra operacion, no una edicion.
     */
    @SerializedName("inventarioId")
    private final Integer inventarioId;

    @SerializedName("cambiarImagen")
    private final boolean cambiarImagen;

    @SerializedName("imagenBase64")
    private final String imagenBase64;

    @SerializedName("rowVersion")
    private final String rowVersion;

    /** Quien hace el cambio, para el historial de existencias. */
    @SerializedName("usuario")
    private final String usuario;

    /** Motivo del cambio: venta, merma, conteo... */
    @SerializedName("nota")
    private final String nota;

    private ProductoRequest(String nombre, double precio, int stock, String descripcion,
                            String codigo, @Nullable String unidad, boolean cambiarImagen,
                            @Nullable String imagenBase64, @Nullable String rowVersion,
                            @Nullable String usuario, @Nullable String nota,
                            @Nullable Integer inventarioId) {
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.codigo = codigo;
        this.unidad = unidad;
        this.cambiarImagen = cambiarImagen;
        this.imagenBase64 = imagenBase64;
        this.rowVersion = rowVersion;
        this.usuario = usuario;
        this.nota = nota;
        this.inventarioId = inventarioId;
    }

    /**
     * Sin tocar la imagen ni la unidad que el producto ya tuviera.
     *
     * Es la forma que usan los ajustes de existencias, que no deben alterar nada
     * más de la ficha.
     */
    public static ProductoRequest sinTocarImagen(String nombre, double precio, int stock,
                                                 String descripcion, String codigo,
                                                 @Nullable String rowVersion,
                                                 @Nullable String usuario,
                                                 @Nullable String nota) {
        return sinTocarImagen(nombre, precio, stock, descripcion, codigo, null,
                rowVersion, usuario, nota);
    }

    public static ProductoRequest sinTocarImagen(String nombre, double precio, int stock,
                                                 String descripcion, String codigo,
                                                 @Nullable String unidad,
                                                 @Nullable String rowVersion,
                                                 @Nullable String usuario,
                                                 @Nullable String nota) {
        return new ProductoRequest(nombre, precio, stock, descripcion, codigo, unidad,
                false, null, rowVersion, usuario, nota, null);
    }

    /**
     * @param imagenBase64 la foto nueva; cadena vacía o null para quitar la que hubiera.
     */
    public static ProductoRequest conImagen(String nombre, double precio, int stock,
                                            String descripcion, String codigo,
                                            @Nullable String imagenBase64,
                                            @Nullable String rowVersion,
                                            @Nullable String usuario) {
        return conImagen(nombre, precio, stock, descripcion, codigo, null,
                imagenBase64, rowVersion, usuario);
    }

    public static ProductoRequest conImagen(String nombre, double precio, int stock,
                                            String descripcion, String codigo,
                                            @Nullable String unidad,
                                            @Nullable String imagenBase64,
                                            @Nullable String rowVersion,
                                            @Nullable String usuario) {
        return conImagen(nombre, precio, stock, descripcion, codigo, unidad,
                imagenBase64, rowVersion, usuario, null);
    }

    /** Alta en un inventario concreto. */
    public static ProductoRequest conImagen(String nombre, double precio, int stock,
                                            String descripcion, String codigo,
                                            @Nullable String unidad,
                                            @Nullable String imagenBase64,
                                            @Nullable String rowVersion,
                                            @Nullable String usuario,
                                            @Nullable Integer inventarioId) {
        return new ProductoRequest(nombre, precio, stock, descripcion, codigo, unidad,
                true, imagenBase64 != null ? imagenBase64 : "", rowVersion, usuario, null,
                inventarioId);
    }

    /** Alta sin foto en un inventario concreto. */
    public static ProductoRequest altaEnInventario(String nombre, double precio, int stock,
                                                   String descripcion, String codigo,
                                                   @Nullable String unidad,
                                                   @Nullable String usuario,
                                                   int inventarioId) {
        return new ProductoRequest(nombre, precio, stock, descripcion, codigo, unidad,
                false, null, null, usuario, null, inventarioId);
    }

    public boolean cambiaImagen() {
        return cambiarImagen;
    }
}
