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

    public long insertarProducto(String nombre, double precio, int stock, String descripcion, String codigo, String rutaImagen) {
        long id = 0;
        try {
            DbHelper dbHelper = new DbHelper(context);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put("nombre", nombre);
            values.put("precio", precio);
            values.put("stock", stock);
            values.put("descripcion", descripcion);
            values.put("codigo", codigo);       // Asegúrate que esta columna exista en DbHelper
            values.put("ruta_imagen", rutaImagen); // Asegúrate que esta columna exista en DbHelper

            id = db.insert(TABLE_PRODUCTOS, null, values);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return id;
    }

    public Cursor readAllData() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            // Aseguramos que traiga TODAS las columnas
            return db.rawQuery("SELECT id, nombre, precio, stock, descripcion, codigo, ruta_imagen FROM " + TABLE_PRODUCTOS, null);
        } catch (Exception e) {
            return null;
        }
    }

    public boolean verificarCodigoExistente(String codigo) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM " + TABLE_PRODUCTOS + " WHERE codigo = ?", new String[]{codigo});
        boolean existe = (cursor.getCount() > 0);
        cursor.close();
        return existe;
    }

    // --- MÉTODOS PARA EDITAR Y ELIMINAR ---

    public boolean editarProducto(String id, String nombre, float precio, int stock, String descripcion, String codigo, String rutaImagen) {
        boolean correcto = false;
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("nombre", nombre);
            values.put("precio", precio);
            values.put("stock", stock);
            values.put("descripcion", descripcion);
            values.put("codigo", codigo);
            values.put("ruta_imagen", rutaImagen);

            db.update(TABLE_PRODUCTOS, values, "id = ?", new String[]{id});
            correcto = true;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            db.close();
        }
        return correcto;
    }

    public boolean eliminarProducto(String id) {
        // Este es para borrado físico (directo), si usas papelera usa moverAPapelera
        boolean correcto = false;
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete(TABLE_PRODUCTOS, "id = ?", new String[]{id});
            correcto = true;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            db.close();
        }
        return correcto;
    }

    public Cursor obtenerProductoPorId(String id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_PRODUCTOS + " WHERE id = ?", new String[]{id});
    }

    // --- MÉTODOS DE PAPELERA (RECUERDA AGREGAR ESTOS SI LOS USA TU APP) ---
    public boolean moverAPapelera(String idProducto) {
        boolean correcto = false;
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            // Copiar a papelera
            db.execSQL("INSERT INTO " + TABLE_PAPELERA + " (nombre, precio, stock, descripcion, codigo, ruta_imagen) " +
                    "SELECT nombre, precio, stock, descripcion, codigo, ruta_imagen FROM " + TABLE_PRODUCTOS + " WHERE id = ?", new String[]{idProducto});
            // Borrar de productos
            db.execSQL("DELETE FROM " + TABLE_PRODUCTOS + " WHERE id = ?", new String[]{idProducto});
            correcto = true;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            db.close();
        }
        return correcto;
    }

    public boolean restaurarProducto(String idPapelera) {
        boolean correcto = false;
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            // Copiar a productos
            db.execSQL("INSERT INTO " + TABLE_PRODUCTOS + " (nombre, precio, stock, descripcion, codigo, ruta_imagen) " +
                    "SELECT nombre, precio, stock, descripcion, codigo, ruta_imagen FROM " + TABLE_PAPELERA + " WHERE id = ?", new String[]{idPapelera});
            // Borrar de papelera
            db.execSQL("DELETE FROM " + TABLE_PAPELERA + " WHERE id = ?", new String[]{idPapelera});
            correcto = true;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            db.close();
        }
        return correcto;
    }

    public boolean eliminarDefinitivamente(String idPapelera) {
        boolean correcto = false;
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete(TABLE_PAPELERA, "id = ?", new String[]{idPapelera});
            correcto = true;
        } catch (Exception ex) { ex.printStackTrace(); } finally { db.close(); }
        return correcto;
    }

    public Cursor leerPapelera() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_PAPELERA, null);
    }
}