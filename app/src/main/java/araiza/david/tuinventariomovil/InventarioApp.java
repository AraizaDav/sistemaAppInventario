package araiza.david.tuinventariomovil;

import android.app.Application;

import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;

/** Punto de arranque: deja listos los ajustes antes de que se cree ninguna pantalla. */
public class InventarioApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Preferencias.inicializar(this, BuildConfig.API_BASE_URL);
        // El repositorio abre la copia local del inventario, que es lo que se pinta
        // nada mas arrancar sin esperar al servidor.
        ProductoRepository.inicializar(this);
        // El tema se fija antes de inflar nada para que no haya un cambio brusco.
        Preferencias.obtener().aplicarTemaGuardado();
    }
}
