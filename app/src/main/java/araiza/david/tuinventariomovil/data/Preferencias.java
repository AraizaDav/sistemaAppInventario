package araiza.david.tuinventariomovil.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Ajustes que el usuario controla desde la app.
 *
 * Se inicializa una sola vez en {@link araiza.david.tuinventariomovil.InventarioApp}
 * para poder leerse desde sitios sin Context, como el cliente HTTP.
 */
public final class Preferencias {

    private static final String ARCHIVO = "ajustes";
    private static final String KEY_URL = "urlServidor";
    private static final String KEY_TEMA = "tema";
    private static final String KEY_VISTA_CUADRICULA = "vistaCuadricula";
    private static final String KEY_UMBRAL_STOCK = "umbralStockBajo";

    /** Por debajo de esta cantidad un producto se marca como stock bajo. */
    public static final int UMBRAL_STOCK_POR_DEFECTO = 5;

    public static final int TEMA_SISTEMA = 0;
    public static final int TEMA_CLARO = 1;
    public static final int TEMA_OSCURO = 2;

    private static volatile Preferencias instancia;

    private final SharedPreferences prefs;
    private final String urlPorDefecto;

    private Preferencias(Context context, String urlPorDefecto) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
        this.urlPorDefecto = urlPorDefecto;
    }

    public static void inicializar(Context context, String urlPorDefecto) {
        if (instancia == null) {
            synchronized (Preferencias.class) {
                if (instancia == null) {
                    instancia = new Preferencias(context, urlPorDefecto);
                }
            }
        }
    }

    public static Preferencias obtener() {
        Preferencias local = instancia;
        if (local == null) {
            throw new IllegalStateException(
                    "Preferencias.inicializar() debe llamarse en Application.onCreate()");
        }
        return local;
    }

    // ------------------------------------------------------------------ servidor

    /** URL en uso: la que haya configurado el usuario o, si no, la de compilacion. */
    public String urlServidor() {
        String guardada = prefs.getString(KEY_URL, null);
        return guardada != null && !guardada.trim().isEmpty() ? guardada : urlPorDefecto;
    }

    public String urlPorDefecto() {
        return urlPorDefecto;
    }

    public boolean usaUrlPersonalizada() {
        String guardada = prefs.getString(KEY_URL, null);
        return guardada != null && !guardada.trim().isEmpty();
    }

    /**
     * Guarda la direccion del backend. Pasar null restaura la de compilacion.
     *
     * @return true si la direccion cambio y hay que rehacer el cliente HTTP.
     */
    public boolean guardarUrlServidor(@Nullable String url) {
        String anterior = urlServidor();
        String normalizada = normalizarUrl(url);

        if (normalizada == null) {
            prefs.edit().remove(KEY_URL).apply();
        } else {
            prefs.edit().putString(KEY_URL, normalizada).apply();
        }
        return !urlServidor().equals(anterior);
    }

    /** Retrofit exige que la URL base termine en barra. */
    @Nullable
    public static String normalizarUrl(@Nullable String url) {
        if (url == null) return null;
        String limpia = url.trim();
        if (limpia.isEmpty()) return null;
        return limpia.endsWith("/") ? limpia : limpia + "/";
    }

    public static boolean urlValida(@Nullable String url) {
        String normalizada = normalizarUrl(url);
        if (normalizada == null) return false;
        return (normalizada.startsWith("http://") || normalizada.startsWith("https://"))
                && normalizada.length() > 10;
    }

    // ---------------------------------------------------------------------- tema

    public int tema() {
        return prefs.getInt(KEY_TEMA, TEMA_SISTEMA);
    }

    public void guardarTema(int tema) {
        prefs.edit().putInt(KEY_TEMA, tema).apply();
        aplicarTema(tema);
    }

    public void aplicarTemaGuardado() {
        aplicarTema(tema());
    }

    private static void aplicarTema(int tema) {
        int modo;
        if (tema == TEMA_CLARO) {
            modo = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (tema == TEMA_OSCURO) {
            modo = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            modo = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        AppCompatDelegate.setDefaultNightMode(modo);
    }

    // --------------------------------------------------------------------- vista

    public boolean vistaCuadricula() {
        return prefs.getBoolean(KEY_VISTA_CUADRICULA, false);
    }

    public void guardarVistaCuadricula(boolean cuadricula) {
        prefs.edit().putBoolean(KEY_VISTA_CUADRICULA, cuadricula).apply();
    }

    // ------------------------------------------------------------- stock minimo

    public int umbralStockBajo() {
        return prefs.getInt(KEY_UMBRAL_STOCK, UMBRAL_STOCK_POR_DEFECTO);
    }

    public void guardarUmbralStockBajo(int umbral) {
        prefs.edit().putInt(KEY_UMBRAL_STOCK, Math.max(1, umbral)).apply();
    }
}
