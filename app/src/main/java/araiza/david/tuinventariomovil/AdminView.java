package araiza.david.tuinventariomovil;

import android.content.Intent; // Faltaba este import para cambiar de pantalla
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.SearchView; // <--- CORRECCIÓN IMPORTANTE: Usamos el nativo
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import araiza.david.tuinventariomovil.db.DbProductos;

public class AdminView extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;
    ImageButton btnAtrasAdmin;
    SearchView searchView; // Ahora coincide con tu XML
    Button btnAgregar;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        // Vinculación de vistas
        recyclerView = findViewById(R.id.listaProductos);
        btnAtrasAdmin = findViewById(R.id.btnAtrasAdmin);
        searchView = findViewById(R.id.buscarProductos);
        btnAgregar = findViewById(R.id.btnAgregarProducto);

        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

        // Configuración del RecyclerView
        productoAdapter = new ProductoAdapter(this, listaProductos);
        recyclerView.setAdapter(productoAdapter);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Cargar datos
        loadDataInBackground();

        // Botón Atrás
        btnAtrasAdmin.setOnClickListener(v -> finish());

        // Botón Agregar (Te faltaba ponerle acción)
        // btnAgregar.setOnClickListener(v -> {
        //     Intent intent = new Intent(AdminView.this, AgregarActivity.class); // Pon aquí el nombre de tu activity de agregar
        //     startActivity(intent);
        // });

        // Listener para el buscador
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (productoAdapter != null) {
                    productoAdapter.filtrar(newText);
                }
                return true;
            }
        });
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
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                cursor.close(); // Cerrar cursor para liberar memoria
            }

            runOnUiThread(() -> {
                // Si la actividad ya se cerró, no actualizamos
                if (isFinishing()) return;

                if (tempList.isEmpty()) {
                    Toast.makeText(AdminView.this, "No hay datos", Toast.LENGTH_SHORT).show();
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