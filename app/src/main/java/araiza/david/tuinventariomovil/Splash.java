package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class Splash extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Ocultar la barra superior (ActionBar) para que se vea pantalla completa
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Esperar 2 segundos y saltar al Login (MainActivity)
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // Verificar si ya hay sesión iniciada (Opcional, pero recomendado)
                // Si prefieres que siempre vaya al MainActivity y que ese decida, usa solo estas 3 lineas:

                Intent intent = new Intent(Splash.this, MainActivity.class);
                startActivity(intent);
                finish(); // Matar el Splash para que no se pueda volver atrás
            }
        }, 1000); // 2000 ms = 2 segundos
    }
}