package araiza.david.tuinventariomovil.data.local;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

/**
 * Acceso a la copia local del inventario.
 *
 * Todos los métodos son síncronos: el repositorio ya los invoca desde su propio
 * hilo de fondo, y Room falla en tiempo de ejecución si alguno se colara en el
 * hilo principal, así que un descuido se detecta enseguida en lugar de convertirse
 * en un tirón silencioso al abrir la pantalla.
 */
@Dao
public interface ProductoDao {

    @Query("SELECT * FROM productos WHERE enPapelera = :papelera ORDER BY id")
    List<ProductoEntity> porListado(boolean papelera);

    @Query("SELECT * FROM productos WHERE id = :id")
    @Nullable
    ProductoEntity porId(int id);

    /**
     * Incluye los de la papelera a proposito: un codigo repetido con algo que esta
     * en la papelera tambien lo rechaza el servidor, y conviene avisar antes.
     */
    @Query("SELECT * FROM productos WHERE codigo = :codigo COLLATE NOCASE LIMIT 1")
    @Nullable
    ProductoEntity porCodigo(String codigo);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardar(List<ProductoEntity> productos);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarUno(ProductoEntity producto);

    @Query("DELETE FROM productos WHERE enPapelera = :papelera")
    void borrarListado(boolean papelera);

    @Query("DELETE FROM productos WHERE id = :id")
    void borrarPorId(int id);

    /**
     * Sustituye por completo uno de los dos listados.
     *
     * En una transacción para que no exista un instante en el que la tabla esté
     * vacía: si el proceso muriera entre el borrado y la inserción, la app abriría
     * la próxima vez sin inventario.
     */
    @Transaction
    default void reemplazarListado(boolean papelera, List<ProductoEntity> productos,
                                   String clave, String firma, long instante) {
        borrarListado(papelera);
        guardar(productos);
        guardarFirma(new FirmaEntity(clave, firma, instante));
    }

    @Query("SELECT firma FROM firmas WHERE clave = :clave")
    @Nullable
    String firma(String clave);

    /** Cuando se guardo por ultima vez este listado; 0 si nunca. */
    @Query("SELECT IFNULL((SELECT instante FROM firmas WHERE clave = :clave), 0)")
    long instante(String clave);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarFirma(FirmaEntity firma);

    @Query("DELETE FROM firmas")
    void borrarFirmas();

    @Query("DELETE FROM productos")
    void borrarTodo();
}
