package araiza.david.tuinventariomovil.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/** Base de datos local del inventario. */
@Database(entities = {ProductoEntity.class, FirmaEntity.class, ConteoEntity.class},
        version = 5, exportSchema = true)
public abstract class InventarioDb extends RoomDatabase {

    private static final String NOMBRE = "inventario.db";

    private static volatile InventarioDb instancia;

    public abstract ProductoDao productos();

    public static InventarioDb obtener(Context context) {
        InventarioDb local = instancia;
        if (local == null) {
            synchronized (InventarioDb.class) {
                local = instancia;
                if (local == null) {
                    local = instancia = Room.databaseBuilder(
                                    context.getApplicationContext(), InventarioDb.class, NOMBRE)
                            // Esto es una caché, no la fuente de la verdad: ante un
                            // cambio de esquema sale más barato descartarla y volver
                            // a descargar que arrastrar migraciones.
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return local;
    }
}
