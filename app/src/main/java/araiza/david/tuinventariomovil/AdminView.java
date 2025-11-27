package araiza.david.tuinventariomovil;

import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import araiza.david.tuinventariomovil.db.DbProductos;

public class AdminView extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;
    SearchView searchView;
    Button btnAgregar;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;
    SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        // 1. CONFIGURAR TOOLBAR (AZUL Y CENTRADA)
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // ESTO OCULTA EL TÍTULO POR DEFECTO
        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        sessionManager = new SessionManager(this);

        recyclerView = findViewById(R.id.listaProductos);
        searchView = findViewById(R.id.buscarProductos);
        btnAgregar = findViewById(R.id.btnAgregarProducto);

        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

        // CONFIGURACIÓN DEL ADAPTADOR (4 Parámetros):
        // Context, Lista, esAdmin=true, esPapelera=false
        productoAdapter = new ProductoAdapter(this, listaProductos, true, false);

        recyclerView.setAdapter(productoAdapter);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadDataInBackground();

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

        // Minimizar app con botón atrás
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }

    // --- MENÚ ---
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.filter_precio_asc) {
            productoAdapter.ordenarPorPrecio(true);
            return true;
        } else if (id == R.id.filter_precio_desc) {
            productoAdapter.ordenarPorPrecio(false);
            return true;
        } else if (id == R.id.filter_az) {
            productoAdapter.ordenarPorNombreAZ();
            return true;
        } else if (id == R.id.action_papelera) {
            Intent intent = new Intent(AdminView.this, PapeleraActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_logout) {
            mostrarDialogoCerrarSesion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void mostrarDialogoCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Estás seguro de que deseas salir?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    sessionManager.logoutUser();
                    Intent intent = new Intent(AdminView.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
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
                if (!isFinishing() && !isDestroyed()) {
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