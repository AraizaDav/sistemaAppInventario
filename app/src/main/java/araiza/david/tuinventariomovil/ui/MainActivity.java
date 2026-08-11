package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Rol;
import araiza.david.tuinventariomovil.databinding.ActivityMainBinding;
import araiza.david.tuinventariomovil.util.Ui;

/** Pantalla de acceso. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding vista;
    private LoginViewModel modelo;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        sesion = new SessionManager(this);
        if (sesion.haySesion()) {
            if (sesion.rol() != Rol.DESCONOCIDO) {
                abrirPantallaPrincipal(sesion.rol());
                return;
            }
            // Sesion guardada sin un rol utilizable: se descarta y se pide acceso.
            sesion.cerrarSesion();
        }

        vista = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        // La cabecera de marca llega hasta el borde de la pantalla, asi que el
        // hueco de la barra de estado se reserva dentro de ella y no en la raiz.
        Ui.aplicarInsetsSinBordeSuperior(vista.getRoot());
        Ui.separarDeLaBarraDeEstado(vista.hero);

        modelo = new ViewModelProvider(this).get(LoginViewModel.class);

        vista.btnIngresar.setOnClickListener(v -> intentarAcceso());
        vista.txtPasswordLogin.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) {
                intentarAcceso();
                return true;
            }
            return false;
        });

        observarModelo();
    }

    private void observarModelo() {
        modelo.cargando().observe(this, cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            vista.btnIngresar.setEnabled(!activo);
            vista.btnIngresar.setText(activo ? R.string.accion_ingresando : R.string.accion_ingresar);
            vista.progressBar.setVisibility(activo ? View.VISIBLE : View.GONE);
        });

        modelo.acceso().observe(this, evento -> {
            Rol rol = evento != null ? evento.consumir() : null;
            if (rol == null) return;

            String usuario = Ui.texto(vista.txtUsuarioLogin);
            sesion.iniciarSesion(usuario, rol);
            Ui.aviso(vista.getRoot(), getString(R.string.bienvenida_usuario, usuario));
            abrirPantallaPrincipal(rol);
        });

        modelo.error().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });
    }

    private void intentarAcceso() {
        String usuario = Ui.texto(vista.txtUsuarioLogin);
        String password = Ui.texto(vista.txtPasswordLogin);

        vista.layoutUsuario.setError(null);
        vista.layoutPassword.setError(null);

        if (usuario.isEmpty()) {
            vista.layoutUsuario.setError(getString(R.string.error_usuario_vacio));
            vista.txtUsuarioLogin.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            vista.layoutPassword.setError(getString(R.string.error_password_vacio));
            vista.txtPasswordLogin.requestFocus();
            return;
        }

        modelo.iniciarSesion(usuario, password);
    }

    private void abrirPantallaPrincipal(Rol rol) {
        Class<?> destino = rol.esAdmin() ? AdminView.class : UserView.class;
        Intent intent = new Intent(this, destino);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
