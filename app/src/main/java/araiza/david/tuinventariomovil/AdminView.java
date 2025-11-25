package araiza.david.tuinventariomovil;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.widget.SearchView;

import java.util.ArrayList;

public class AdminView extends AppCompatActivity {

    private ArrayList<Producto> lista;
    private ProductoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        RecyclerView recyclerView = findViewById(R.id.listaProductos);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        lista = new ArrayList<>();

        Intent intent = getIntent();

        if (intent != null &&
                intent.hasExtra("NOMBRE") &&
                intent.hasExtra("PRECIO") &&
                intent.hasExtra("STOCK") &&
                intent.hasExtra("DESCRIPCION")) {

            String nombre = intent.getStringExtra("NOMBRE");
            double precio = intent.getDoubleExtra("PRECIO", 0);
            int stock = intent.getIntExtra("STOCK", 0);
            String descripcion = intent.getStringExtra("DESCRIPCION");

            lista.add(new Producto(nombre, precio, stock, descripcion));
        }

        adapter = new ProductoAdapter(this, lista);
        recyclerView.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.buscarProductos);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String s) {
                adapter.filtrar(s);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String s) {
                adapter.filtrar(s);
                return true;
            }
        });
    }
}
