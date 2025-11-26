package araiza.david.tuinventariomovil.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

public class DbProductos extends DbHelper {

    Context context;

    public DbProductos(@Nullable Context context) {
        super(context);
        this.context = context;
    }

    // MÉTODO PARA INSERTAR (Actualizado para recibir código)
    public long insertarProducto(String nombre, Float precio, Integer stock, String descripcion, String codigo, String imagen) {
        long id = 0;
        try {
            DbHelper dbHelper = new DbHelper(context);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put("nombre", nombre);
            values.put("precio", precio);
            values.put("stock", stock);
            values.put("descripcion", descripcion);
            values.put("codigo", codigo); // <--- NUEVO CAMPO
            values.put("imagen", imagen);

            id = db.insert(TABLE_PRODUCTOS, null, values);
        } catch (Exception ex) {
            ex.toString();
        }
        return id;
    }

    // MÉTODO PARA EDITAR (EL QUE TE DABA ERROR)
    // Ahora recibe 7 argumentos: id + 6 campos
    public boolean editarProducto(String id, String nombre, Float precio, Integer stock, String descripcion, String codigo, String imagen) {
        boolean correcto = false;

        DbHelper dbHelper = new DbHelper(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {
            ContentValues values = new ContentValues();
            values.put("nombre", nombre);
            values.put("precio", precio);
            values.put("stock", stock);
            values.put("descripcion", descripcion);
            values.put("codigo", codigo); // <--- AHORA SÍ LO RECIBE Y LO GUARDA
            values.put("imagen", imagen);

            // Actualizamos donde el ID coincida
            long result = db.update(TABLE_PRODUCTOS, values, "id=?", new String[]{id});

            if (result != -1) {
                correcto = true;
            }
        } catch (Exception ex) {
            ex.toString();
            correcto = false;
        }
        return correcto;
    }

    // MÉTODO PARA ELIMINAR
    public boolean eliminarProducto(String id) {
        boolean correcto = false;
        DbHelper dbHelper = new DbHelper(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {
            long result = db.delete(TABLE_PRODUCTOS, "id=?", new String[]{id});
            if (result != -1) {
                correcto = true;
            }
        } catch (Exception ex) {
            ex.toString();
            correcto = false;
        }
        return correcto;
    }

    // TRAER UN SOLO PRODUCTO POR ID (Para llenar el formulario de editar)
    public Cursor obtenerProductoPorId(String id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        if (db != null) {
            cursor = db.rawQuery("SELECT * FROM " + TABLE_PRODUCTOS + " WHERE id = ?", new String[]{id});
        }
        return cursor;
    }

    // VALIDAR SI EL CÓDIGO YA EXISTE (Para evitar duplicados al crear)
    public boolean verificarCodigoExistente(String codigo) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_PRODUCTOS + " WHERE codigo = ?", new String[]{codigo});
        boolean existe = (cursor.getCount() > 0);
        cursor.close();
        return existe;
    }
}