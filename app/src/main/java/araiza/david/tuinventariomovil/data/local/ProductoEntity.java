package araiza.david.tuinventariomovil.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Copia local de un producto.
 *
 * Guardar el inventario en el móvil es lo que permite que la app abra al instante
 * con los últimos datos conocidos y siga siendo consultable sin conexión, en lugar
 * de quedarse en blanco esperando al servidor.
 *
 * Solo se guardan los datos de la ficha: los bytes de las fotos los cachea Glide
 * por su cuenta, y duplicarlos aquí engordaría la base de datos sin ganar nada.
 */
@Entity(tableName = "productos", indices = {@Index({"inventarioId", "enPapelera"})})
public class ProductoEntity {

    @PrimaryKey
    public int id;

    /**
     * Inventario al que pertenece.
     *
     * Sin esto, cambiar de inventario mostraria los productos del anterior hasta
     * que terminara la primera sincronizacion.
     */
    @ColumnInfo(defaultValue = "0")
    public int inventarioId;

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String nombre = "";

    public double precio;

    public int stock;

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String descripcion = "";

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String codigo = "";

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String unidad = "";

    public boolean enPapelera;

    public boolean tieneImagen;

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String imagenVersion = "";

    @NonNull
    @ColumnInfo(defaultValue = "")
    public String rowVersion = "";

    public static ProductoEntity desde(@NonNull Producto producto) {
        ProductoEntity entidad = new ProductoEntity();
        entidad.id = producto.getId() != null ? producto.getId() : 0;
        entidad.inventarioId = producto.getInventarioId();
        entidad.nombre = producto.getNombre();
        entidad.precio = producto.getPrecio();
        entidad.stock = producto.getStock();
        entidad.descripcion = producto.getDescripcion();
        entidad.codigo = producto.getCodigo();
        entidad.unidad = producto.getUnidad();
        entidad.enPapelera = producto.isEnPapelera();
        entidad.tieneImagen = producto.tieneImagen();
        entidad.imagenVersion = producto.getImagenVersion();
        entidad.rowVersion = producto.getRowVersion();
        return entidad;
    }

    public Producto aModelo() {
        return new Producto(id, nombre, precio, stock, descripcion, codigo, unidad,
                enPapelera, tieneImagen, imagenVersion, rowVersion);
    }

    public static List<ProductoEntity> desde(@NonNull List<Producto> productos) {
        List<ProductoEntity> entidades = new ArrayList<>(productos.size());
        for (Producto producto : productos) {
            if (producto.getId() != null) entidades.add(desde(producto));
        }
        return entidades;
    }

    public static List<Producto> aModelos(@NonNull List<ProductoEntity> entidades) {
        List<Producto> productos = new ArrayList<>(entidades.size());
        for (ProductoEntity entidad : entidades) {
            productos.add(entidad.aModelo());
        }
        return productos;
    }
}
