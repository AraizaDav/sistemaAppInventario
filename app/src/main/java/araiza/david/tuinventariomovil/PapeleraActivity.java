package araiza.david.tuinventariomovil;

import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_papelera);

        sessionManager = new SessionManager(this);
        String rolUsuario = sessionManager.getRol();
        boolean esAdmin = "Admin".equalsIgnoreCase(rolUsuario);

// 1. CONFIGURAR TOOLBAR
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);

            // Cargar tu icono personalizado
            android.graphics.drawable.Drawable flecha = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.arrow_ios_back_svgrepo_com);

            if (flecha != null) {
                // --- AQUÍ ESTÁ EL TRUCO ---
                // Leemos el atributo "colorDeTextoSuperior" que ya tienes en tus temas
                android.util.TypedValue typedValue = new android.util.TypedValue();
                boolean encontrado = getTheme().resolveAttribute(R.attr.colorDeTextoSuperior, typedValue, true);

                if (encontrado) {
                    // Si estamos en modo Light, typedValue.data será AZUL
                    // Si estamos en modo Dark, typedValue.data será BLANCO
                    flecha.setTint(typedValue.data);
                } else {
                    // Por seguridad, blanco por defecto
                    flecha.setTint(getResources().getColor(R.color.white));
                }

                // Aplicamos el icono ya pintado
                toolbar.setNavigationIcon(flecha);
            }
        }

        TextView titulo = findViewById(R.id.toolbar_title);
        if(titulo != null) titulo.setText("PAPELERA");

        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.listaProductos);
        searchView = findViewById(R.id.buscarProductos);

        dbProductos = new DbProductos(this);
        listaPapelera = new ArrayList<>();

        adapter = new ProductoAdapter(this, listaPapelera, esAdmin, true);

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        cargarDatosPapelera();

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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Ocultamos opciones que no tienen sentido en la papelera
        MenuItem itemPapelera = menu.findItem(R.id.action_papelera);
        if (itemPapelera != null) itemPapelera.setVisible(false);
        MenuItem itemLogout = menu.findItem(R.id.action_logout);
        if (itemLogout != null) itemLogout.setVisible(false);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        // --- FILTROS DE FECHA (AGREGADOS AQUÍ TAMBIÉN) ---
        if (id == R.id.filter_recientes) {
            adapter.ordenarPorFecha(true); // TRUE = Más nuevos primero
            return true;
        } else if (id == R.id.filter_antiguos) {
            adapter.ordenarPorFecha(false); // FALSE = Más viejos primero
            return true;

            // --- FILTROS DE PRECIO Y NOMBRE ---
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
                                cursor.getString(0),
                                cursor.getString(1),
                                Double.parseDouble(cursor.getString(2)),
                                Integer.parseInt(cursor.getString(3)),
                                cursor.getString(4),
                                cursor.getString(5),
                                cursor.getString(6)
                        ));
                    } catch (Exception e) { e.printStackTrace(); }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                if (!isFinishing()) {
                    adapter.actualizarLista(tempList);
                    if (tempList.isEmpty()) {
                        Toast.makeText(PapeleraActivity.this, "Papelera vacía", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }).start();
    }
}