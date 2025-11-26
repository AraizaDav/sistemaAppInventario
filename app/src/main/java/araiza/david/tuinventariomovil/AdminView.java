package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View; // Necesario para ImageButton/Button
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.SearchView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import araiza.david.tuinventariomovil.db.DbProductos;

public class AdminView extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;

    // OJO: Si en tu XML es <Button> usa Button, si es <ImageButton> usa ImageButton.
    // Asumiré ImageButton basado en tu último archivo enviado, cámbialo si usas el botón rojo cuadrado.
    ImageButton btnCerrarSesion;

    SearchView searchView;
    Button btnAgregar;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;
    SessionManager sessionManager; // <--- Sesión

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        sessionManager = new SessionManager(this);

        recyclerView = findViewById(R.id.listaProductos);

        // Asumiendo que el ID en XML es 'imageButton' o 'btnAtrasAdmin'
        btnCerrarSesion = findViewById(R.id.imageButton); // O el ID que tengas en tu XML

        searchView = findViewById(R.id.buscarProductos);
        btnAgregar = findViewById(R.id.btnAgregarProducto);

        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

        productoAdapter = new ProductoAdapter(this, listaProductos, true);
        recyclerView.setAdapter(productoAdapter);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadDataInBackground();

        // --- LÓGICA DE CERRAR SESIÓN ---
        btnCerrarSesion.setOnClickListener(v -> {
            sessionManager.logoutUser(); // Borra datos
            Intent intent = new Intent(AdminView.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Borra historial
            startActivity(intent);
            finish();
        });

        btnAgregar.setOnClickListener(v -> {
            Intent intent = new Intent(AdminView.this, FormCrearProducto.class);
            startActivity(intent);
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) { return false; }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (productoAdapter != null) productoAdapter.filtrar(newText);
                return true;
            }
        });

        // --- MANEJO DEL BOTÓN FÍSICO "ATRÁS" ---
        // Esto hace que la app se minimice en lugar de cerrarse o volver al login
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true); // Minimiza la app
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
                        String codigo = cursor.getString(5);
                        String ruta = cursor.getString(6);
                        tempList.add(new Producto(id, nombre, precio, stock, descripcion, codigo, ruta));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) { // Evita crashes si sales rápido
                    productoAdapter.actualizarLista(tempList);
                    if (tempList.isEmpty()) {
                        Toast.makeText(AdminView.this, "No hay productos", Toast.LENGTH_SHORT).show();
                    }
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