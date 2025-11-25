package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import araiza.david.tuinventariomovil.db.CustomAdapter;
import araiza.david.tuinventariomovil.db.DbProductos;

public class AdminView extends AppCompatActivity {

    RecyclerView recyclerView;
    DbProductos dbProductos;
    ArrayList<String> idArr, nombreArr, precioArr, stockArr, descripcionArr, rutasArr;
    ImageButton btnAtrasAdmin;
    Button btnAgregarProducto;
    CustomAdapter customAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view);

        recyclerView = findViewById(R.id.listaProductos);
        btnAtrasAdmin = findViewById(R.id.btnAtrasAdmin);
        btnAgregarProducto = findViewById(R.id.btnAgregarProducto);

        dbProductos = new DbProductos(this);
        idArr = new ArrayList<>();
        nombreArr = new ArrayList<>();
        precioArr = new ArrayList<>();
        stockArr = new ArrayList<>();
        descripcionArr = new ArrayList<>();
        rutasArr = new ArrayList<>();

        storeDataInArrays();

        customAdapter = new CustomAdapter(this, idArr, nombreArr, precioArr, stockArr, descripcionArr, rutasArr, true);

        recyclerView.setAdapter(customAdapter);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnAtrasAdmin.setOnClickListener(v -> finish());

        btnAgregarProducto.setOnClickListener(v -> {
            Intent intent = new Intent(AdminView.this, FormCrearProducto.class);
            startActivity(intent);

        });

    }

    void storeDataInArrays(){
        Cursor cursor = dbProductos.readAllData();
        if(cursor.getCount() == 0){
            Toast.makeText(this, "No hay datos", Toast.LENGTH_SHORT).show();
        } else{
            while (cursor.moveToNext()){
                idArr.add(cursor.getString(0));
                nombreArr.add(cursor.getString(1));
                precioArr.add(cursor.getString(2));
                stockArr.add(cursor.getString(3));
                descripcionArr.add(cursor.getString(4));
                rutasArr.add(cursor.getString(6));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (customAdapter != null) {
            idArr.clear();
            nombreArr.clear();
            precioArr.clear();
            stockArr.clear();
            descripcionArr.clear();
            rutasArr.clear();
            storeDataInArrays();
            customAdapter.notifyDataSetChanged();
        }
    }
}