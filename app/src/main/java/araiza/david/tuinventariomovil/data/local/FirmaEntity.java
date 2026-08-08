package araiza.david.tuinventariomovil.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * Firma del inventario con la que se guardó cada listado.
 *
 * Vive junto a los datos y no en las preferencias a propósito: si se borra la base
 * local, la firma se va con ella y la siguiente sincronización vuelve a descargar
 * todo, en lugar de creerse al día con la caché vacía.
 */
@Entity(tableName = "firmas")
public class FirmaEntity {

    /** Qué listado describe: los productos activos o la papelera. */
    @PrimaryKey
    @NonNull
    public String clave = "";

    @NonNull
    public String firma = "";

    /**
     * Cuando se consiguio esta copia, en milisegundos desde la epoca.
     *
     * Va junto a la firma y no en las preferencias: si se borra la base local, la
     * fecha se va con ella, y no queda una antiguedad que no corresponde a nada.
     */
    @ColumnInfo(defaultValue = "0")
    public long instante;

    public FirmaEntity() {
    }

    /** Room usa el constructor sin argumentos; este es solo para el codigo. */
    @Ignore
    public FirmaEntity(@NonNull String clave, @NonNull String firma, long instante) {
        this.clave = clave;
        this.firma = firma;
        this.instante = instante;
    }
}
