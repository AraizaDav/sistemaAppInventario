package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class DbHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 2; // Importante: Subimos la versión a 2 para que se actualice
    private static final String DATABASE_NOMBRE = "productos.db";

    // Nombres de las tablas
    public static final String TABLE_PRODUCTOS = "T_PRODUCTOS";
    public static final String TABLE_USUARIOS = "T_USUARIOS";

    public DbHelper(@Nullable Context context){
        super(context, DATABASE_NOMBRE, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase){

        // 1. Crear Tabla Productos (Tu código original)
        sqLiteDatabase.execSQL("CREATE TABLE " + TABLE_PRODUCTOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nombre TEXT NOT NULL," +
                "precio REAL NOT NULL," +
                "stock INTEGER NOT NULL," +
                "descripcion TEXT," +
                "codigo TEXT NOT NULL UNIQUE," +
                "imagen TEXT)");

        // 2. Crear Tabla Usuarios (Nueva funcionalidad)
        sqLiteDatabase.execSQL("CREATE TABLE " + TABLE_USUARIOS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "usuario TEXT NOT NULL UNIQUE," +
                "password TEXT NOT NULL," +
                "rol TEXT NOT NULL)"); // El campo 'rol' nos dirá si es Admin o Usuario

        // 3. Insertar los dos usuarios por defecto automáticamente
        // Usuario Admin (usuario: admin, pass: 1234)
        sqLiteDatabase.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('admin', 'admin1234', 'Admin')");

        // Usuario Normal (usuario: user, pass: 1234)
        sqLiteDatabase.execSQL("INSERT INTO " + TABLE_USUARIOS + " (usuario, password, rol) VALUES ('user', 'usuario1234', 'Usuario')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase sqLiteDatabase, int oldVersion, int newVersion){
        // Si la base de datos cambia de versión, borramos y creamos de nuevo
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTOS);
        sqLiteDatabase.execSQL("DROP TABLE IF EXISTS " + TABLE_USUARIOS);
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

    // --- NUEVO MÉTODO PARA LOGIN ---
    // Retorna el ROL del usuario si las credenciales son correctas, o null si fallan
    public String validarLogin(String usuario, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String rolEncontrado = null;

        // Consulta segura para evitar inyecciones SQL
        String query = "SELECT rol FROM " + TABLE_USUARIOS + " WHERE usuario = ? AND password = ?";
        String[] selectionArgs = {usuario, password};

        Cursor cursor = db.rawQuery(query, selectionArgs);

        if (cursor != null && cursor.moveToFirst()) {
            // Si encontró un registro, obtenemos el rol (columna 0 porque solo pedimos 'rol')
            rolEncontrado = cursor.getString(0);
            cursor.close();
        }

        return rolEncontrado;
    }
}