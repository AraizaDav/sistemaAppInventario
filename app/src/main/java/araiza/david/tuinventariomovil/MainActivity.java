package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast; // Necesario para mostrar mensajes

import androidx.appcompat.app.AppCompatActivity;

// IMPORTAR LA CLASE DE LA BASE DE DATOS
import araiza.david.tuinventariomovil.db.DbHelper;

public class MainActivity extends AppCompatActivity {

    // Cambiado 'etUser' a 'etUsuario' para coincidir con la lógica
    public Button btnLogin;
    public EditText etUsuario, etPassword;

    // Declaramos el DbHelper
    DbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnLogin = findViewById(R.id.btnIngresar);
        // NOTA: Asegúrate que el ID en tu XML sea R.id.etUsuario, si no, usa R.id.etUser
        etUsuario = findViewById(R.id.txtUsuarioLogin);
        etPassword = findViewById(R.id.txtPasswordLogin);

        // Inicializar la base de datos
        dbHelper = new DbHelper(this);

        // Configurar el listener del botón
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ValidarCredenciales();
            }
        });

        // La configuración de EdgeToEdge no es necesaria para la lógica, pero puedes dejarla:
        /*
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        */
    }

    // --- LÓGICA DE VALIDACIÓN ---
    private void ValidarCredenciales() {
        String usuario = etUsuario.getText().toString();
        String pass = etPassword.getText().toString();

        if (usuario.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Debe ingresar usuario y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        // Llamamos al método de la base de datos
        String rol = dbHelper.validarLogin(usuario, pass);

        if (rol != null) {
            // Credenciales correctas
            Toast.makeText(this, "Bienvenido " + rol, Toast.LENGTH_SHORT).show();

            // 1. Decisión de vista
            if (rol.equals("Admin")) {
                // Ir a la vista del Administrador
                Intent intent = new Intent(MainActivity.this, AdminView.class);
                startActivity(intent);
                finish();
            } else if (rol.equals("Usuario")) {
                // Ir a la vista del Usuario normal
                Intent intent = new Intent(MainActivity.this, UserView.class);
                startActivity(intent);
                finish();
            }
        } else {
            // Credenciales incorrectas
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
        }
    } // Cierre del método ValidarCredenciales
} // Cierre de la clase MainActivity