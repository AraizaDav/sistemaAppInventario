package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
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

public class UserView extends AppCompatActivity {

    RecyclerView rv_main;
    SearchView searchView;
    ImageButton btnEscanearUser;
    DbProductos dbProductos;
    ProductoAdapter productoAdapter;
    List<Producto> listaProductos;
    SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_view);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        sessionManager = new SessionManager(this);
        rv_main = findViewById(R.id.rvMain);
        searchView = findViewById(R.id.buscarProductosUser);
        btnEscanearUser = findViewById(R.id.btnEscanearUser);

        dbProductos = new DbProductos(this);
        listaProductos = new ArrayList<>();

        productoAdapter = new ProductoAdapter(this, listaProductos, false, false);

        rv_main.setAdapter(productoAdapter);
        rv_main.setLayoutManager(new LinearLayoutManager(this));
        rv_main.setHasFixedSize(true);
        rv_main.setItemViewCacheSize(20);

        loadDataInBackground();

        btnEscanearUser.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(UserView.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Buscar producto");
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
            public void handleOnBackPressed() { moveTaskToBack(true); }
        });
    }

    private final ActivityResultLauncher<Intent> scanLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                IntentResult intentResult = IntentIntegrator.parseActivityResult(result.getResultCode(), result.getData());
                if (intentResult != null && intentResult.getContents() != null) {
                    String codigo = intentResult.getContents();
                    searchView.setIconified(false);
                    searchView.setQuery(codigo, false);
                    searchView.clearFocus();
                    Toast.makeText(this, "Filtrado: " + codigo, Toast.LENGTH_SHORT).show();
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
        else if (id == R.id.action_papelera) { startActivity(new Intent(UserView.this, PapeleraActivity.class)); return true; }
        else if (id == R.id.action_logout) { mostrarDialogoCerrarSesion(); return true; }
        return super.onOptionsItemSelected(item);
    }

    private void mostrarDialogoCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Estás seguro de que deseas salir?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    sessionManager.logoutUser();
                    Intent intent = new Intent(UserView.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // --- SOLUCIÓN AL BUG DE FILTRADO ---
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
                if (!isFinishing()) {
                    productoAdapter.actualizarLista(tempList);
                    // Si hay texto en el buscador, re-aplicar filtro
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