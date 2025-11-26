package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class DbHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 2;
    private static final String DATABASE_NOMBRE = "productos.db";
    public static final String TABLE_PRODUCTOS = "T_PRODUCTOS";

    public static final String TABLE_USUARIOS = "T_USUARIOS";
    public DbHelper(@Nullable Context context){
        super(context, DATABASE_NOMBRE, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase){
       //'REAL' en lugar de FLOAT (Es el estándar de SQLite para decimales)
        // 'UNIQUE' al código de barras (No puede haber 2 productos con el mismo código)

        sqLiteDatabase.execSQL("CREATE TABLE " + TABLE_PRODUCTOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nombre TEXT NOT NULL," +
                "precio REAL NOT NULL," +
                "stock INTEGER NOT NULL," +
                "descripcion TEXT," +
                "codigo TEXT NOT NULL UNIQUE," +
                "imagen TEXT)");

        // 2. Crear Tabla Usuarios
        sqLiteDatabase.execSQL("CREATE TABLE " + TABLE_USUARIOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "usuario TEXT NOT NULL UNIQUE," +
                "password TEXT NOT NULL," +
                "rol TEXT NOT NULL)");

// 3. Insertar los usuarios por defecto (Admin y User)
        sqLiteDatabase.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('admin', '1234', 'Admin')");
        sqLiteDatabase.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('user', '1234', 'Usuario')");
    }




    @Override
    public void onUpgrade(SQLiteDatabase sqLiteDatabase, int oldVersion, int newVersion){

        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTOS);
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_USUARIOS);
        onCreate(sqLiteDatabase);

    }

    public Cursor readAllData(){
        String query = "SELECT * FROM "+TABLE_PRODUCTOS;
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = null;
        if(db != null){
            cursor = db.rawQuery(query, null);
        }
        return cursor;
    }

    // Método para validar si el usuario existe
    public String validarLogin(String usuario, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String rolEncontrado = null;

        // Buscamos el rol donde coincidan usuario y contraseña
        Cursor cursor = db.rawQuery("SELECT rol FROM " + TABLE_USUARIOS + " WHERE usuario=? AND password=?", new String[]{usuario, password});

        if (cursor.moveToFirst()) {
            rolEncontrado = cursor.getString(0); // Tomamos el rol
        }

        cursor.close(); // Cerramos para liberar memoria
        return rolEncontrado;
    }
}
