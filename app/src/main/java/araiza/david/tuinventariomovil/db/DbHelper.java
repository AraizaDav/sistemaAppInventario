package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class DbHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 2;
    private static final String DATABASE_NOMBRE = "productos.db";

    // Nombres de las tablas
    public static final String TABLE_PRODUCTOS = "T_PRODUCTOS";
    public static final String TABLE_USUARIOS = "T_USUARIOS";
    public static final String TABLE_PAPELERA = "t_papelera"; // Definimos esto también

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

        // 3. Tabla Usuarios (ESTO ES LO QUE FALTABA)
        db.execSQL("CREATE TABLE " + TABLE_USUARIOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "usuario TEXT NOT NULL," +
                "password TEXT NOT NULL," +
                "rol TEXT NOT NULL)");

        // 4. INSERTAR USUARIOS POR DEFECTO
        // Sin esto, no podrías iniciar sesión porque la tabla estaría vacía
        db.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('admin', 'admin', 'Admin')");
        db.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('user', 'user', 'Usuario')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase sqLiteDatabase, int oldVersion, int newVersion){
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTOS);
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_USUARIOS);
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_PAPELERA);
        onCreate(sqLiteDatabase);
    }

    // Tu método original para productos
    public Cursor readAllData(){
        String query = "SELECT * FROM "+TABLE_PRODUCTOS;
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = null;
        if(db != null){
            cursor = db.rawQuery(query, null);
        }
        return cursor;
    }

    // Método para validar Login
    public String validarLogin(String usuario, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String rolEncontrado = null;

        String query = "SELECT rol FROM " + TABLE_USUARIOS + " WHERE usuario = ? AND password = ?";
        String[] selectionArgs = {usuario, password};

        Cursor cursor = db.rawQuery(query, selectionArgs);

        if (cursor != null && cursor.moveToFirst()) {
            rolEncontrado = cursor.getString(0);
            cursor.close();
        }

        return rolEncontrado;
    }
}