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
                            String codigo, boolean cambiarImagen,
                            @Nullable String imagenBase64, @Nullable String rowVersion,
                            @Nullable String usuario, @Nullable String nota) {
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
        this.descripcion = descripcion;
        this.codigo = codigo;
        this.cambiarImagen = cambiarImagen;
        this.imagenBase64 = imagenBase64;
        this.rowVersion = rowVersion;
        this.usuario = usuario;
        this.nota = nota;
    }

    /** Sin tocar la imagen que el producto ya tuviera en el servidor. */
    public static ProductoRequest sinTocarImagen(String nombre, double precio, int stock,
                                                 String descripcion, String codigo,
                                                 @Nullable String rowVersion,
                                                 @Nullable String usuario,
                                                 @Nullable String nota) {
        return new ProductoRequest(nombre, precio, stock, descripcion, codigo,
                false, null, rowVersion, usuario, nota);
    }

    /**
     * @param imagenBase64 la foto nueva; cadena vacía o null para quitar la que hubiera.
     */
    public static ProductoRequest conImagen(String nombre, double precio, int stock,
                                            String descripcion, String codigo,
                                            @Nullable String imagenBase64,
                                            @Nullable String rowVersion,
                                            @Nullable String usuario) {
        return new ProductoRequest(nombre, precio, stock, descripcion, codigo,
                true, imagenBase64 != null ? imagenBase64 : "", rowVersion, usuario, null);
    }

    public boolean cambiaImagen() {
        return cambiarImagen;
    }
}
