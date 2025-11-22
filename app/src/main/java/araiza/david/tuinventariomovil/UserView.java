package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import araiza.david.tuinventariomovil.db.CustomAdapter;
import araiza.david.tuinventariomovil.db.DbProductos;

public class UserView extends AppCompatActivity {
    RecyclerView rv_main;
    ArrayList<String> idArr, nombreArr, precioArr, stockArr, descripcionArr, rutasArr;
    DbProductos dbProductos;
    CustomAdapter customAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_view);

        rv_main = findViewById(R.id.rvMain);

        dbProductos = new DbProductos(UserView.this);
        idArr = new ArrayList<>();
        nombreArr = new ArrayList<>();
        precioArr = new ArrayList<>();
        stockArr = new ArrayList<>();
        descripcionArr = new ArrayList<>();
        rutasArr = new ArrayList<>();

        storeDataInArrays();

        customAdapter = new CustomAdapter(UserView.this, idArr, nombreArr, precioArr, stockArr, descripcionArr, rutasArr);
        rv_main.setAdapter(customAdapter);
        rv_main.setLayoutManager(new LinearLayoutManager(UserView.this));

        loadDataInBackground();
    }

    void loadDataInBackground() {
        Toast.makeText(this, "Espera...", Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                idArr.clear();
                nombreArr.clear();
                precioArr.clear();
                stockArr.clear();
                descripcionArr.clear();
                rutasArr.clear();

                storeDataInArrays();

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (customAdapter != null) {
                            customAdapter.notifyDataSetChanged();
                        }
                    }
                });
            }
        }).start();
    }
    void storeDataInArrays(){
        Cursor cursor = dbProductos.readAllData();

        if(cursor == null || cursor.getCount() == 0){
            Toast.makeText(this, "No hay productos.", Toast.LENGTH_SHORT).show();
        } else{
            int contador = 0;
            while (cursor.moveToNext()){
                idArr.add(cursor.getString(0));
                nombreArr.add(cursor.getString(1));
                precioArr.add("$ "+cursor.getString(2));
                stockArr.add("Cantidad: "+cursor.getString(3));
                descripcionArr.add(cursor.getString(4));
                rutasArr.add(cursor.getString(6));
                contador ++;
            }
        }

        if (cursor != null) {
            cursor.close();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDataInBackground();
    }

    public void backLogin(View view){
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
    }
}