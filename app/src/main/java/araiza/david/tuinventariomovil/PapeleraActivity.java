package araiza.david.tuinventariomovil;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_papelera); // Usamos el XML nuevo

        sessionManager = new SessionManager(this);
        String rolUsuario = sessionManager.getRol();
        boolean esAdmin = "Admin".equalsIgnoreCase(rolUsuario);

        // 1. CONFIGURAR TOOLBAR
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Ocultar título por defecto y botón atrás estándar (si lo hubiera)
        if(getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Configurar título centrado manualmente (por seguridad)
        TextView titulo = findViewById(R.id.toolbar_title);
        if(titulo != null) titulo.setText("PAPELERA");

        // Acción de la flecha atrás de la toolbar
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.listaProductos);
        dbProductos = new DbProductos(this);
        listaPapelera = new ArrayList<>();

        // 2. CONFIGURAR ADAPTADOR
        // Parámetros: Context, Lista, esAdmin (Dinámico), esPapelera (Siempre true aquí)
        // Si esAdmin es false, el adaptador ocultará los botones de Restaurar/Borrar
        adapter = new ProductoAdapter(this, listaPapelera, esAdmin, true);

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        cargarDatosPapelera();
    }

    public void cargarDatosPapelera() {
        listaPapelera.clear();
        Cursor cursor = dbProductos.leerPapelera();
        if (cursor != null && cursor.getCount() > 0) {
            while (cursor.moveToNext()) {
                try {
                    listaPapelera.add(new Producto(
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
        adapter.notifyDataSetChanged();
        if (listaPapelera.isEmpty()) {
            Toast.makeText(this, "Papelera vacía", Toast.LENGTH_SHORT).show();
        }
    }
}