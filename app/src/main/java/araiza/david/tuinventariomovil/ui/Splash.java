package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Rol;
import araiza.david.tuinventariomovil.databinding.ActivitySplashBinding;

/** Presentacion inicial; decide a que pantalla entrar segun la sesion guardada. */
public class Splash extends AppCompatActivity {

    /**
     * Que queria hacer el usuario al entrar desde un acceso directo. Se recibe aqui
     * y se reenvia a la pantalla que corresponda segun el rol.
     */
    public static final String EXTRA_ACCION = "ACCION_DIRECTA";

    public static final String ACCION_ESCANEAR = "escanear";
    public static final String ACCION_CONTEO = "conteo";

    /**
     * Lo que se queda la imagen de bienvenida despues del arranque del sistema.
     * Antes eran 900 ms sobre una pantalla que el sistema ya habia mostrado; ahora
     * las dos se encadenan y con menos tiempo se ve igual sin hacer esperar.
     */
    private static final long DURACION_MS = 500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable continuar = this::abrirSiguientePantalla;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Toma el control de la pantalla de arranque del sistema para que se funda
        // con la nuestra en lugar de mostrarse una detras de otra.
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(ActivitySplashBinding.inflate(getLayoutInflater()).getRoot());

        handler.postDelayed(continuar, DURACION_MS);
    }

    @Override
    protected void onDestroy() {
        // Sin esto, el Runnable seguiria vivo y lanzaria una Activity sobre una
        // pantalla ya destruida si el usuario sale durante la animacion.
        handler.removeCallbacks(continuar);
        super.onDestroy();
    }

    private void abrirSiguientePantalla() {
        if (isFinishing() || isDestroyed()) return;

        SessionManager sesion = new SessionManager(this);
        Class<?> destino;
        if (sesion.haySesion() && sesion.rol() != Rol.DESCONOCIDO) {
            destino = sesion.rol().esAdmin() ? AdminView.class : UserView.class;
        } else {
            destino = MainActivity.class;
        }

        Intent intent = new Intent(this, destino);

        // El acceso directo solo se propaga si la pantalla de destino puede
        // atenderlo: pedir un conteo con una sesion de consulta no lleva a ningun
        // sitio, y es mejor abrir el inventario sin mas que mostrar un error.
        String accion = getIntent().getStringExtra(EXTRA_ACCION);
        if (accion != null && destino != MainActivity.class) {
            boolean esAdmin = sesion.rol().esAdmin();
            if (ACCION_ESCANEAR.equals(accion) || (ACCION_CONTEO.equals(accion) && esAdmin)) {
                intent.putExtra(EXTRA_ACCION, accion);
            }
        }

        startActivity(intent);
        finish();
    }
}
