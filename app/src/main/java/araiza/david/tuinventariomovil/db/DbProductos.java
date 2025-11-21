package araiza.david.tuinventariomovil.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import android.database.Cursor;

import androidx.annotation.Nullable;

public class DbProductos extends DbHelper {
    Context context;

    public DbProductos(@Nullable Context context){
        super(context);
        this.context = context;
    }

    public long insertarProducto(String nombre, Float precio, Integer stock, String descripcion, String codigo, String imagen){

        DbHelper dbHelper = new DbHelper(context);

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("nombre", nombre);
        values.put("precio", precio);
        values.put("stock", stock);
        values.put("descripcion", descripcion);
        values.put("codigo", codigo);

        if(imagen == null) {
            values.put("imagen", "");
        } else {
            values.put("imagen", imagen);
        }

        long id = db.insert(TABLE_PRODUCTOS, null, values);
        // db.close();

        return id;
    }

    public boolean verificarCodigoExistente(String codigo) {
        DbHelper dbHelper = new DbHelper(context);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_PRODUCTOS + " WHERE codigo = ?", new String[]{codigo});

        boolean existe = false;
        if (cursor.moveToFirst()) {
            existe = true; // Si el cursor encontró algo, es que sí existe
        }

        cursor.close();
        return existe;
    }


}