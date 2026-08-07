package araiza.david.tuinventariomovil.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.model.CambiosInventario;
import araiza.david.tuinventariomovil.data.model.FiltroStock;
import araiza.david.tuinventariomovil.data.model.OrdenProducto;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ResumenInventario;
import araiza.david.tuinventariomovil.util.Evento;
import araiza.david.tuinventariomovil.util.Sondeo;

/**
 * Estado del listado de inventario: datos, orden, busqueda, filtro de existencias
 * y cifras de resumen.
 *
 * Vive fuera de la Activity, asi que rotar la pantalla no vuelve a descargar el
 * inventario ni pierde lo que el usuario tenia seleccionado.
 */
public class InventarioViewModel extends AndroidViewModel {

    /**
     * Ritmo del sondeo del inventario.
     *
     * Cada comprobacion solo pide la firma del inventario -unas decenas de bytes- y
     * unicamente descarga la lista si esa firma cambio, asi que se puede consultar a
     * menudo. Aun asi el intervalo se va espaciando mientras no pasa nada: con el
     * inventario en reposo no hay motivo para seguir preguntando cada diez segundos,
     * y en cuanto aparece un cambio vuelve al ritmo rapido.
     */
    private static final long SINCRONIZACION_MINIMA_MS = 10_000L;
    private static final long SINCRONIZACION_MAXIMA_MS = 60_000L;

    private final ProductoRepository repositorio = ProductoRepository.obtener();
    private final boolean papelera;

    private final MutableLiveData<List<Producto>> productos =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<ResumenInventario> resumen =
            new MutableLiveData<>(ResumenInventario.VACIO);
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    private final MutableLiveData<Evento<Producto>> enviadoAPapelera = new MutableLiveData<>();
    private final MutableLiveData<Evento<CambiosInventario>> cambiosRemotos = new MutableLiveData<>();

    /** Sondeo periodico mientras la pantalla esta en primer plano. */
    private final Sondeo sondeo = new Sondeo(
            SINCRONIZACION_MINIMA_MS, SINCRONIZACION_MAXIMA_MS, this::sincronizar);

    /**
     * Sube con cada cambio hecho desde la propia app. Permite descartar la respuesta
     * de un sondeo que salio antes de ese cambio y volveria con datos ya viejos.
     */
    private int versionLocal;

    /** Lista tal cual llego del servidor, antes de filtrar. */
    private List<Producto> origen = Collections.emptyList();
    private OrdenProducto orden = OrdenProducto.RECIENTES;
    private FiltroStock filtroStock = FiltroStock.TODOS;
    private String consulta = "";
    private boolean cargaInicialHecha;

    /** Umbral con el que se calculo la vista actual. */
    private int umbralAplicado = -1;

    public InventarioViewModel(@NonNull Application application, boolean papelera) {
        super(application);
        this.papelera = papelera;
    }

    public LiveData<List<Producto>> productos() {
        return productos;
    }

    public LiveData<ResumenInventario> resumen() {
        return resumen;
    }

    public LiveData<Boolean> cargando() {
        return cargando;
    }

    public LiveData<Evento<String>> mensaje() {
        return mensaje;
    }

    /** Cambios hechos por otra persona, detectados por el sondeo periodico. */
    public LiveData<Evento<CambiosInventario>> cambiosRemotos() {
        return cambiosRemotos;
    }

    /** Se emite tras enviar un producto a la papelera, para ofrecer deshacer. */
    public LiveData<Evento<Producto>> enviadoAPapelera() {
        return enviadoAPapelera;
    }

    public OrdenProducto orden() {
        return orden;
    }

    public FiltroStock filtroStock() {
        return filtroStock;
    }

    public String consulta() {
        return consulta;
    }

    public boolean esPapelera() {
        return papelera;
    }

    /** Copia inmutable del inventario completo, para exportar. */
    public List<Producto> todos() {
        return origen;
    }

    // ------------------------------------------------------------------ acciones

    /** Carga si aun no hay datos; no repite el trabajo tras una rotacion. */
    public void cargarSiHaceFalta() {
        if (cargaInicialHecha) return;
        cargaInicialHecha = true;

        // Lo que ya esta guardado en el movil se pinta de inmediato, para que la
        // pantalla no aparezca vacia mientras responde el servidor. Sin cobertura,
        // esto es lo unico que se vera, y es mejor que nada.
        repositorio.cargarLocal(papelera, new RespuestaCallback<List<Producto>>() {
            @Override
            public void alCompletar(List<Producto> guardados) {
                // Si la red se adelanto, sus datos son mas frescos que estos.
                if (origen.isEmpty() && !guardados.isEmpty()) {
                    origen = guardados;
                    publicarVista();
                }
            }

            @Override
            public void alFallar(String error) {
                // Leer la copia local no falla; y si lo hiciera, la sincronizacion
                // que arranca justo despues traeria los datos igualmente.
            }
        });

        cargar(false);
    }

    /**
     * @param forzar descarga aunque el servidor diga que nada ha cambiado. Se usa al
     *               tirar de la lista para refrescar, donde el usuario espera que la
     *               app compruebe de verdad en lugar de fiarse de su copia.
     */
    public void cargar(boolean forzar) {
        if (Boolean.TRUE.equals(cargando.getValue())) return;

        cargaInicialHecha = true;
        cargando.setValue(true);
        int versionAlSalir = versionLocal;

        repositorio.sincronizar(papelera, forzar, new ProductoRepository.SincronizacionCallback() {
            @Override
            public void alCompletar(@Nullable List<Producto> datos) {
                cargando.setValue(false);
                // null significa que el servidor confirmo que no habia novedades y
                // que ni siquiera se llego a descargar la lista.
                if (datos == null) return;
                if (versionAlSalir != versionLocal) return;

                origen = datos;
                publicarVista();
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                // Con datos ya en pantalla el error se calla: salieron de la copia
                // local y avisar de que la red fallo solo estorba.
                if (origen.isEmpty()) mensaje.setValue(new Evento<>(error));
            }
        });
    }

    public void cambiarOrden(OrdenProducto nuevo) {
        if (orden == nuevo) return;
        orden = nuevo;
        publicarVista();
    }

    public void cambiarFiltroStock(FiltroStock nuevo) {
        if (filtroStock == nuevo) return;
        filtroStock = nuevo;
        publicarVista();
    }

    public void buscar(@Nullable String texto) {
        String normalizado = texto != null ? texto.trim() : "";
        if (consulta.equals(normalizado)) return;
        consulta = normalizado;
        publicarVista();
    }

    /**
     * Reaplica los filtros si el umbral de stock bajo cambio en los ajustes. Se
     * llama al volver a la pantalla; si nada cambio no rehace el trabajo.
     */
    public void refrescarSiCambioElUmbral() {
        if (Preferencias.obtener().umbralStockBajo() == umbralAplicado) return;
        publicarVista();
    }

    @Nullable
    public Producto buscarPorCodigo(@Nullable String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return null;
        String objetivo = codigo.trim();
        for (Producto p : origen) {
            if (p.getCodigo().equalsIgnoreCase(objetivo)) return p;
        }
        return null;
    }

    public void moverAPapelera(Producto producto) {
        ejecutarMutacion(producto, null, cb -> repositorio.moverAPapelera(producto.getId(), cb),
                () -> enviadoAPapelera.setValue(new Evento<>(producto)));
    }

    public void restaurar(Producto producto) {
        ejecutarMutacion(producto, getApplication().getString(R.string.msg_producto_restaurado),
                cb -> repositorio.restaurar(producto.getId(), cb), null);
    }

    /** Deshace un envio a la papelera y devuelve el producto al inventario. */
    public void deshacerEnvioAPapelera(Producto producto) {
        repositorio.restaurar(producto.getId(), new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                List<Producto> restaurados = new ArrayList<>(origen);
                restaurados.add(producto);
                origen = Collections.unmodifiableList(restaurados);
                versionLocal++;
                publicarVista();
            }

            @Override
            public void alFallar(String error) {
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    public void eliminarDefinitivamente(Producto producto) {
        ejecutarMutacion(producto, getApplication().getString(R.string.msg_producto_eliminado),
                cb -> repositorio.eliminarDefinitivamente(producto.getId(), cb), null);
    }

    // ----------------------------------------------------------- sincronizacion

    /**
     * Arranca el sondeo del servidor. Se llama al entrar en primer plano: fuera de
     * la pantalla no tiene sentido gastar red ni bateria.
     */
    public void iniciarSincronizacion() {
        sondeo.iniciar();
    }

    public void detenerSincronizacion() {
        sondeo.detener();
    }

    /**
     * Comprueba en silencio si el inventario cambio y, solo en ese caso, lo descarga.
     *
     * No toca el indicador de carga: es una comprobacion de fondo y no debe
     * parpadear en la cara del usuario.
     */
    private void sincronizar() {
        // Si ya hay una carga en marcha, esa traera los datos frescos.
        if (Boolean.TRUE.equals(cargando.getValue())) {
            reprogramar(false);
            return;
        }

        int versionAlSalir = versionLocal;

        repositorio.sincronizar(papelera, false, new ProductoRepository.SincronizacionCallback() {
            @Override
            public void alCompletar(@Nullable List<Producto> datos) {
                if (datos == null) {
                    // La firma no cambio: no se descargo nada.
                    reprogramar(false);
                    return;
                }

                // Entre la peticion y la respuesta el usuario pudo borrar o restaurar
                // algo; aplicar esta lista resucitaria lo que acaba de quitar.
                if (versionAlSalir != versionLocal) {
                    reprogramar(false);
                    return;
                }

                CambiosInventario cambios = CambiosInventario.entre(origen, datos);
                if (cambios.hayCambios()) {
                    origen = datos;
                    publicarVista();
                    cambiosRemotos.setValue(new Evento<>(cambios));
                }
                reprogramar(cambios.hayCambios());
            }

            @Override
            public void alFallar(String error) {
                // Un fallo de red puntual no se comunica: el sondeo es silencioso y
                // el usuario ya vera el error si refresca a mano.
                reprogramar(false);
            }
        });
    }

    private void reprogramar(boolean huboCambios) {
        sondeo.programarSiguiente(huboCambios);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        detenerSincronizacion();
    }

    // ------------------------------------------------------------------- interno

    private void ejecutarMutacion(Producto objetivo, @Nullable String exito,
                                  Mutacion mutacion, @Nullable Runnable alTerminar) {
        mutacion.ejecutar(new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                // Se quita de la lista en local: el servidor ya confirmo, no hace
                // falta volver a descargar todo el inventario para verlo reflejado.
                List<Producto> restantes = new ArrayList<>(origen);
                restantes.remove(objetivo);
                origen = Collections.unmodifiableList(restantes);
                versionLocal++;
                publicarVista();

                if (exito != null) mensaje.setValue(new Evento<>(exito));
                if (alTerminar != null) alTerminar.run();
            }

            @Override
            public void alFallar(String error) {
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    private void publicarVista() {
        int umbral = Preferencias.obtener().umbralStockBajo();
        umbralAplicado = umbral;
        String filtro = consulta.toLowerCase(Locale.getDefault());

        List<Producto> vista = new ArrayList<>(origen.size());
        for (Producto p : origen) {
            if (!filtroStock.admite(p, umbral)) continue;
            if (!filtro.isEmpty() && !coincide(p, filtro)) continue;
            vista.add(p);
        }

        Collections.sort(vista, orden.comparador());
        productos.setValue(vista);
        // El resumen describe el inventario completo, no lo que quede tras filtrar.
        resumen.setValue(ResumenInventario.calcular(origen, umbral));
    }

    private static boolean coincide(Producto producto, String filtroEnMinusculas) {
        Locale local = Locale.getDefault();
        return producto.getNombre().toLowerCase(local).contains(filtroEnMinusculas)
                || producto.getCodigo().toLowerCase(local).contains(filtroEnMinusculas)
                || producto.getDescripcion().toLowerCase(local).contains(filtroEnMinusculas);
    }

    private interface Mutacion {
        void ejecutar(RespuestaCallback<Void> callback);
    }

    /** Necesaria porque el ViewModel decide su fuente (activos o papelera) al crearse. */
    public static final class Factory implements ViewModelProvider.Factory {

        private final Application application;
        private final boolean papelera;

        public Factory(@NonNull Application application, boolean papelera) {
            this.application = application;
            this.papelera = papelera;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(InventarioViewModel.class)) {
                return (T) new InventarioViewModel(application, papelera);
            }
            throw new IllegalArgumentException("ViewModel no soportado: " + modelClass);
        }
    }
}
