package araiza.david.tuinventariomovil.util;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

/**
 * Repite una comprobacion contra el servidor mientras la pantalla esta a la vista.
 *
 * Agrupa el reloj y el {@link RitmoSincronizacion}, que estaban repetidos en cada
 * ViewModel que necesitaba vigilar cambios.
 */
public final class Sondeo {

    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final RitmoSincronizacion ritmo;
    private final Runnable tarea;

    private boolean activo;

    /**
     * @param comprobacion trabajo a repetir. Debe terminar llamando a
     *                     {@link #programarSiguiente(boolean)}, tanto si acaba bien
     *                     como si falla, o el sondeo se detiene.
     */
    public Sondeo(long minimoMs, long maximoMs, @NonNull Runnable comprobacion) {
        this.ritmo = new RitmoSincronizacion(minimoMs, maximoMs);
        this.tarea = () -> {
            if (activo) comprobacion.run();
        };
    }

    public boolean activo() {
        return activo;
    }

    /** Arranca desde el ritmo rapido. Sin efecto si ya estaba en marcha. */
    public void iniciar() {
        if (activo) return;
        activo = true;
        reloj.postDelayed(tarea, ritmo.reiniciar());
    }

    public void detener() {
        activo = false;
        reloj.removeCallbacks(tarea);
    }

    /**
     * @param huboCambios acerca la siguiente comprobacion; si no, la espacia.
     */
    public void programarSiguiente(boolean huboCambios) {
        if (!activo) return;
        reloj.removeCallbacks(tarea);
        reloj.postDelayed(tarea, ritmo.siguiente(huboCambios));
    }
}
