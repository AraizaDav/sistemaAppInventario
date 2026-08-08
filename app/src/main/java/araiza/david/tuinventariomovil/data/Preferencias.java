package araiza.david.tuinventariomovil.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import araiza.david.tuinventariomovil.data.model.FiltroStock;
import araiza.david.tuinventariomovil.data.model.OrdenProducto;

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
    private static final String KEY_AVISO_DIARIO = "avisoDiarioStock";
    private static final String KEY_ORDEN = "ordenListado";
    private static final String KEY_FILTRO_STOCK = "filtroStock";
    private static final String KEY_ESCANEO_CONTINUO = "escaneoContinuo";
    private static final String KEY_INVENTARIO = "inventarioActivo";
    private static final String KEY_INVENTARIO_NOMBRE = "inventarioActivoNombre";

    /** Todavia no se ha elegido inventario; hay que preguntarle al servidor. */
    public static final int SIN_INVENTARIO = 0;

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

    // ------------------------------------------------------------ aviso diario

    /** Recordatorio diario de existencias; desactivado mientras no se pida. */
    public boolean avisoDiarioActivo() {
        return prefs.getBoolean(KEY_AVISO_DIARIO, false);
    }

    public void guardarAvisoDiario(boolean activo) {
        prefs.edit().putBoolean(KEY_AVISO_DIARIO, activo).apply();
    }

    // -------------------------------------------------------- vista del listado

    /**
     * Como estaba ordenado el listado la ultima vez.
     *
     * Se guarda el nombre de la constante y no su posicion: reordenar el enum
     * cambiaria el significado de los valores ya guardados en los moviles.
     */
    public OrdenProducto orden() {
        return leerEnum(KEY_ORDEN, OrdenProducto.class, OrdenProducto.RECIENTES);
    }

    public void guardarOrden(OrdenProducto orden) {
        prefs.edit().putString(KEY_ORDEN, orden.name()).apply();
    }

    public FiltroStock filtroStock() {
        return leerEnum(KEY_FILTRO_STOCK, FiltroStock.class, FiltroStock.TODOS);
    }

    public void guardarFiltroStock(FiltroStock filtro) {
        prefs.edit().putString(KEY_FILTRO_STOCK, filtro.name()).apply();
    }

    // -------------------------------------------------------------- recuento

    /**
     * Si el lector se reabre solo tras cada lectura durante un recuento.
     *
     * Apagado por defecto: reabrirlo impide corregir sobre la marcha, y solo
     * compensa contando muchas unidades iguales seguidas.
     */
    public boolean escaneoContinuo() {
        return prefs.getBoolean(KEY_ESCANEO_CONTINUO, false);
    }

    public void guardarEscaneoContinuo(boolean continuo) {
        prefs.edit().putBoolean(KEY_ESCANEO_CONTINUO, continuo).apply();
    }

    // ------------------------------------------------------------- inventario

    /**
     * Inventario con el que se esta trabajando, o {@link #SIN_INVENTARIO} si aun
     * no se ha elegido ninguno.
     */
    public int inventarioActivo() {
        return prefs.getInt(KEY_INVENTARIO, SIN_INVENTARIO);
    }

    /**
     * Nombre del inventario activo.
     *
     * Se guarda junto al id para poder pintarlo en la barra sin esperar al
     * servidor: al abrir la app sin cobertura, el titulo sigue diciendo en que
     * inventario se esta trabajando.
     */
    public String nombreInventarioActivo() {
        String nombre = prefs.getString(KEY_INVENTARIO_NOMBRE, null);
        return nombre != null ? nombre : "";
    }

    public void guardarInventarioActivo(int id, String nombre) {
        prefs.edit()
                .putInt(KEY_INVENTARIO, id)
                .putString(KEY_INVENTARIO_NOMBRE, nombre != null ? nombre : "")
                .apply();
    }

    public void olvidarInventarioActivo() {
        prefs.edit().remove(KEY_INVENTARIO).remove(KEY_INVENTARIO_NOMBRE).apply();
    }

    /** Cae al valor por defecto si lo guardado ya no existe en el enum. */
    private <T extends Enum<T>> T leerEnum(String clave, Class<T> tipo, T porDefecto) {
        String guardado = prefs.getString(clave, null);
        if (guardado == null) return porDefecto;
        try {
            return Enum.valueOf(tipo, guardado);
        } catch (IllegalArgumentException e) {
            return porDefecto;
        }
    }
}
