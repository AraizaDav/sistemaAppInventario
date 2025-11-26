package araiza.david.tuinventariomovil;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    TextInputEditText txtUsuario, txtPassword;
    Button btnIngresar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtUsuario = findViewById(R.id.txtUsuarioLogin);
        txtPassword = findViewById(R.id.txtPasswordLogin);
        btnIngresar = findViewById(R.id.btnIngresar);

        btnIngresar.setOnClickListener(v -> validarLogin());
    }

    private void validarLogin() {
        String usuario = txtUsuario.getText().toString().trim();
        String password = txtPassword.getText().toString().trim();

        if (usuario.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor ingrese usuario y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        if (usuario.equals("admin") && password.equals("admin1234")) {
            Toast.makeText(this, "Bienvenido Administrador", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(MainActivity.this, AdminView.class);
            startActivity(intent);
        }


        else if (usuario.equals("user") && password.equals("user1234")) {
            Toast.makeText(this, "Bienvenido Usuario", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(MainActivity.this, UserView.class);
            startActivity(intent);
        }
        else {
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
        }
    }
}