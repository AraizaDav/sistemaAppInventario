package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.SearchView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.List;

import araiza.david.tuinventariomovil.db.DbProductos;

public class AdminView extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;
    SearchView searchView;
    Button btnAgregar;
    ImageButton btnEscanear;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;
    SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        sessionManager = new SessionManager(this);

        recyclerView = findViewById(R.id.listaProductos);
        searchView = findViewById(R.id.buscarProductos);
        btnAgregar = findViewById(R.id.btnAgregarProducto);
        btnEscanear = findViewById(R.id.btnEscanear);

        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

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

        btnEscanear.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(AdminView.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Escanea el código del producto");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(false);
            scanLauncher.launch(integrator.createScanIntent());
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

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }

    private final ActivityResultLauncher<Intent> scanLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                IntentResult intentResult = IntentIntegrator.parseActivityResult(result.getResultCode(), result.getData());
                if (intentResult != null && intentResult.getContents() != null) {
                    String codigo = intentResult.getContents();

                    if (dbProductos.verificarCodigoExistente(codigo)) {
                        // A) SI EXISTE: Poner texto en buscador
                        searchView.setIconified(false);
                        searchView.setQuery(codigo, false);
                        searchView.clearFocus();
                        // El filtro se aplicará, pero cuidado con onResume (ver corrección abajo)
                        Toast.makeText(this, "Producto encontrado", Toast.LENGTH_SHORT).show();
                    } else {
                        // B) NO EXISTE: Redirigir
                        Intent intent = new Intent(AdminView.this, FormCrearProducto.class);
                        intent.putExtra("CODIGO_ESCANEADO", codigo);
                        startActivity(intent);
                    }
                }
            }
    );

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.filter_recientes) { productoAdapter.ordenarPorFecha(true); return true; }
        else if (id == R.id.filter_antiguos) { productoAdapter.ordenarPorFecha(false); return true; }
        else if (id == R.id.filter_precio_asc) { productoAdapter.ordenarPorPrecio(true); return true; }
        else if (id == R.id.filter_precio_desc) { productoAdapter.ordenarPorPrecio(false); return true; }
        else if (id == R.id.filter_az) { productoAdapter.ordenarPorNombreAZ(); return true; }
        else if (id == R.id.action_papelera) { startActivity(new Intent(AdminView.this, PapeleraActivity.class)); return true; }
        else if (id == R.id.action_logout) { mostrarDialogoCerrarSesion(); return true; }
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

    // --- AQUÍ ESTÁ LA SOLUCIÓN AL PROBLEMA DE TENER QUE BORRAR UN DÍGITO ---
    void loadDataInBackground() {
        new Thread(() -> {
            Cursor cursor = dbProductos.readAllData();
            List<Producto> tempList = new ArrayList<>();
            if (cursor != null && cursor.getCount() > 0) {
                while (cursor.moveToNext()) {
                    try {
                        tempList.add(new Producto(
                                cursor.getString(0), cursor.getString(1), Double.parseDouble(cursor.getString(2)),
                                Integer.parseInt(cursor.getString(3)), cursor.getString(4), cursor.getString(5), cursor.getString(6)
                        ));
                    } catch (Exception e) { e.printStackTrace(); }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    productoAdapter.actualizarLista(tempList);

                    // ¡ESTA LÍNEA ARREGLA EL BUG!
                    // Si hay texto en el buscador (porque el escáner lo puso), volvemos a filtrar
                    // inmediatamente después de cargar la lista completa.
                    if (searchView != null && !searchView.getQuery().toString().isEmpty()) {
                        productoAdapter.filtrar(searchView.getQuery().toString());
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