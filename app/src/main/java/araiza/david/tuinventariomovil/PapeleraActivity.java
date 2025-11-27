package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ImageButton;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.List;

import araiza.david.tuinventariomovil.db.DbProductos;

public class PapeleraActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;
    ProductoAdapter adapter;
    List<Producto> listaPapelera;
    SessionManager sessionManager;
    SearchView searchView;
    ImageButton btnEscanearPapelera;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_papelera);

        sessionManager = new SessionManager(this);
        String rolUsuario = sessionManager.getRol();
        boolean esAdmin = "Admin".equalsIgnoreCase(rolUsuario);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);

            android.graphics.drawable.Drawable flecha = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.arrow_ios_back_svgrepo_com);
            if (flecha != null) {
                android.util.TypedValue typedValue = new android.util.TypedValue();
                boolean encontrado = getTheme().resolveAttribute(R.attr.colorDeTextoSuperior, typedValue, true);
                if (encontrado) flecha.setTint(typedValue.data);
                else flecha.setTint(getResources().getColor(R.color.white));
                toolbar.setNavigationIcon(flecha);
            }
        }

        TextView titulo = findViewById(R.id.toolbar_title);
        if(titulo != null) titulo.setText("PAPELERA");
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.listaProductos);
        searchView = findViewById(R.id.buscarProductos);
        btnEscanearPapelera = findViewById(R.id.btnEscanearPapelera);

        dbProductos = new DbProductos(this);
        listaPapelera = new ArrayList<>();

        adapter = new ProductoAdapter(this, listaPapelera, esAdmin, true);

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        cargarDatosPapelera();

        btnEscanearPapelera.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(PapeleraActivity.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Buscar en papelera");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(false);
            scanLauncher.launch(integrator.createScanIntent());
        });

        if (searchView != null) {
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) { return false; }
                @Override
                public boolean onQueryTextChange(String newText) {
                    if (adapter != null) adapter.filtrar(newText);
                    return true;
                }
            });
        }
    }

    // --- CORRECCIÓN DE FILTRADO INSTANTÁNEO ---
    private final ActivityResultLauncher<Intent> scanLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                IntentResult intentResult = IntentIntegrator.parseActivityResult(result.getResultCode(), result.getData());
                if (intentResult != null && intentResult.getContents() != null) {
                    String codigo = intentResult.getContents();

                    searchView.setIconified(false);
                    searchView.setQuery(codigo, false);
                    searchView.clearFocus();
                    if(adapter != null) adapter.filtrar(codigo);

                    Toast.makeText(this, "Filtrado por código", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem itemPapelera = menu.findItem(R.id.action_papelera);
        if (itemPapelera != null) itemPapelera.setVisible(false);
        MenuItem itemLogout = menu.findItem(R.id.action_logout);
        if (itemLogout != null) itemLogout.setVisible(false);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.filter_recientes) {
            adapter.ordenarPorFecha(true); return true;
        } else if (id == R.id.filter_antiguos) {
            adapter.ordenarPorFecha(false); return true;
        } else if (id == R.id.filter_precio_asc) {
            adapter.ordenarPorPrecio(true); return true;
        } else if (id == R.id.filter_precio_desc) {
            adapter.ordenarPorPrecio(false); return true;
        } else if (id == R.id.filter_az) {
            adapter.ordenarPorNombreAZ(); return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void cargarDatosPapelera() {
        new Thread(() -> {
            Cursor cursor = dbProductos.leerPapelera();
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
                if (!isFinishing()) adapter.actualizarLista(tempList);
            });
        }).start();
    }
}