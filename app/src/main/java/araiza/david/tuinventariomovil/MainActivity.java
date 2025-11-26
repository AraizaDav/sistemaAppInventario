package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import araiza.david.tuinventariomovil.db.DbHelper;

public class MainActivity extends AppCompatActivity {

    public Button btnLogin;
    public EditText etUsuario, etPassword;
    DbHelper dbHelper;
    SessionManager sessionManager; // <--- 1. Variable nueva

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 2. VERIFICAR SESIÓN ANTES DE CARGAR LA VISTA
        sessionManager = new SessionManager(this);
        if (sessionManager.checkLogin()) {
            String rolGuardado = sessionManager.getRol();
            redirigirSegunRol(rolGuardado);
            return; // Detenemos la ejecución del resto del onCreate
        }

        setContentView(R.layout.activity_main);

        btnLogin = findViewById(R.id.btnIngresar);
        etUsuario = findViewById(R.id.txtUsuarioLogin);
        etPassword = findViewById(R.id.txtPasswordLogin);

        dbHelper = new DbHelper(this);

        btnLogin.setOnClickListener(v -> ValidarCredenciales());
    }

    private void ValidarCredenciales() {
        String usuario = etUsuario.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (usuario.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Debe ingresar usuario y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        String rol = dbHelper.validarLogin(usuario, pass);

        if (rol != null) {
            // 3. GUARDAR SESIÓN AL INGRESAR
            sessionManager.crearSesionLogin(rol);
            Toast.makeText(this, "Bienvenido " + rol, Toast.LENGTH_SHORT).show();
            redirigirSegunRol(rol);
        } else {
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
        }
    }

    // Método auxiliar para no repetir código
    private void redirigirSegunRol(String rol) {
        Intent intent;
        if (rol.equals("Admin")) {
            intent = new Intent(MainActivity.this, AdminView.class);
        } else {
            intent = new Intent(MainActivity.this, UserView.class);
        }
        startActivity(intent);
        finish(); // <--- IMPORTANTE: Mata el MainActivity para que no vuelva aquí con "Atrás"
    }
}