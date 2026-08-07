package araiza.david.tuinventariomovil.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pool compartido para el trabajo pesado (imágenes) fuera del hilo principal. */
public final class AppExecutors {

    private static final ExecutorService DISCO =
            Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "inventario-io");
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            });

    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private AppExecutors() {
    }

    public static void enSegundoPlano(Runnable tarea) {
        DISCO.execute(tarea);
    }

    public static void enHiloPrincipal(Runnable tarea) {
        PRINCIPAL.post(tarea);
    }
}
