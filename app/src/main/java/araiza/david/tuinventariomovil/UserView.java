package araiza.david.tuinventariomovil;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import araiza.david.tuinventariomovil.db.DbProductos;

public class UserView extends AppCompatActivity {

    RecyclerView rv_main;
    ImageButton btnAtrasUser;
    DbProductos dbProductos;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_view);

        rv_main = findViewById(R.id.rvMain);
        btnAtrasUser = findViewById(R.id.btnAtrasUser);
        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

        productoAdapter = new ProductoAdapter(this, listaProductos, false);
        rv_main.setAdapter(productoAdapter);
        rv_main.setLayoutManager(new LinearLayoutManager(this));
        rv_main.setHasFixedSize(true);
        rv_main.setItemViewCacheSize(20);

        loadDataInBackground();

        btnAtrasUser.setOnClickListener(v -> finish());
    }

    void loadDataInBackground() {
        new Thread(() -> {
            Cursor cursor = dbProductos.readAllData();
            List<Producto> tempList = new ArrayList<>();

            if (cursor != null && cursor.getCount() > 0) {
                while (cursor.moveToNext()) {
                    try {
                        String id = cursor.getString(0);
                        String nombre = cursor.getString(1);
                        double precio = Double.parseDouble(cursor.getString(2));
                        int stock = Integer.parseInt(cursor.getString(3));
                        String descripcion = cursor.getString(4);
                        String ruta = cursor.getString(6);

                        tempList.add(new Producto(id, nombre, precio, stock, descripcion, ruta));
                    } catch (NumberFormatException e) {
                        e.printStackTrace();
                    }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                if (tempList.isEmpty()) {
                    Toast.makeText(UserView.this, "No hay productos.", Toast.LENGTH_SHORT).show();
                } else {
                    productoAdapter.actualizarLista(tempList);
                }
            });
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDataInBackground();
    }
}