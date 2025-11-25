package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {
Button btnCrear, btnVusuario, btnCrear2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnCrear = findViewById(R.id.btnCrear);
        btnVusuario = findViewById(R.id.btnVusuario);
        btnCrear2 = findViewById(R.id.btnCrear2);

        btnCrear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent IraCrear = new Intent(MainActivity.this, FormCrearProducto.class);
                startActivity(IraCrear);
            }
        });

        btnVusuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent vistaUsuario = new Intent(MainActivity.this, UserView.class);
                startActivity(vistaUsuario);
            }
        });

        btnCrear2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, AdminView.class);
                startActivity(intent);
            }
        });


    }
}