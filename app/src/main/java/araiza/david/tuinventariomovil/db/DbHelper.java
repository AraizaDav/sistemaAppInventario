package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class DbHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 2;
    private static final String DATABASE_NOMBRE = "productos.db";

    // Nombres de las tablas públicas para usarlas en otras clases
    public static final String TABLE_PRODUCTOS = "t_productos";
    public static final String TABLE_USUARIOS = "t_usuarios";
    public static final String TABLE_PAPELERA = "t_papelera";

    public DbHelper(@Nullable Context context){
        super(context, DATABASE_NOMBRE, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Tabla Productos
        db.execSQL("CREATE TABLE " + TABLE_PRODUCTOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nombre TEXT NOT NULL," +
                "precio REAL NOT NULL," +
                "stock INTEGER NOT NULL," +
                "descripcion TEXT," +
                "codigo TEXT," +
                "ruta_imagen TEXT)");

        // 2. Tabla Papelera
        db.execSQL("CREATE TABLE " + TABLE_PAPELERA + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nombre TEXT NOT NULL," +
                "precio REAL NOT NULL," +
                "stock INTEGER NOT NULL," +
                "descripcion TEXT," +
                "codigo TEXT," +
                "ruta_imagen TEXT)");

        // 3. Tabla Usuarios
        db.execSQL("CREATE TABLE " + TABLE_USUARIOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "usuario TEXT NOT NULL," +
                "password TEXT NOT NULL," +
                "rol TEXT NOT NULL)");

        // 4. Usuarios por defecto
        db.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('admin', 'admin', 'Admin')");
        db.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('user', 'user', 'Usuario')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion){
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USUARIOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PAPELERA);
        onCreate(db);
    }

    // Método login
    public String validarLogin(String usuario, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String rolEncontrado = null;
        Cursor cursor = db.rawQuery("SELECT rol FROM " + TABLE_USUARIOS + " WHERE usuario = ? AND password = ?", new String[]{usuario, password});
        if (cursor != null && cursor.moveToFirst()) {
            rolEncontrado = cursor.getString(0);
            cursor.close();
        }
        return rolEncontrado;
    }
}