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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.CambiosInventario;
import araiza.david.tuinventariomovil.data.model.EstadoDatos;
import araiza.david.tuinventariomovil.data.model.FiltroStock;
import araiza.david.tuinventariomovil.data.model.OrdenProducto;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ProductoRequest;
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
    private final MutableLiveData<Evento<Producto>> ajusteRapido = new MutableLiveData<>();
    private final MutableLiveData<Evento<List<Producto>>> loteAPapelera =
            new MutableLiveData<>();
    private final MutableLiveData<EstadoDatos> estadoDatos =
            new MutableLiveData<>(EstadoDatos.AL_DIA);

    /**
     * Ids marcados en el modo de seleccion multiple.
     *
     * Vive en el ViewModel y no en la Activity a proposito: el modo contextual de
     * Android se destruye al rotar la pantalla, y con el se perderia una seleccion
     * de veinte productos hecha a mano.
     */
    private final Set<Integer> seleccion = new LinkedHashSet<>();
    private final MutableLiveData<Set<Integer>> seleccionados =
            new MutableLiveData<>(Collections.emptySet());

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

    // Arrancan con lo que el usuario dejo la ultima vez. Antes se volvia a
    // "Mas recientes" y "Todos" en cada arranque, y habia que reajustarlo siempre.
    private OrdenProducto orden = Preferencias.obtener().orden();
    private FiltroStock filtroStock = FiltroStock.TODOS;
    private String consulta = "";
    private boolean cargaInicialHecha;

    /** Umbral con el que se calculo la vista actual. */
    private int umbralAplicado = -1;

    public InventarioViewModel(@NonNull Application application, boolean papelera) {
        super(application);
        this.papelera = papelera;
        // La papelera no tiene filtro de existencias: recordarlo ahi dejaria la
        // pantalla vacia sin motivo aparente.
        if (!papelera) {
            this.filtroStock = Preferencias.obtener().filtroStock();
        }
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

    /** Si lo que se ve viene del servidor o de la copia guardada en el movil. */
    public LiveData<EstadoDatos> estadoDatos() {
        return estadoDatos;
    }

    /**
     * Anota que el servidor no responde y averigua de cuando es la copia local.
     *
     * La consulta va a la base local en lugar de guardarse en memoria porque el
     * dato tiene que ser correcto tambien al abrir la app sin cobertura, cuando
     * nunca ha llegado a haber una sincronizacion en esta sesion.
     */
    private void marcarDesconectado() {
        repositorio.ultimaSincronizacion(papelera, instante ->
                estadoDatos.setValue(EstadoDatos.desconectado(instante)));
    }

    /** Productos que acaban de irse a la papelera en lote, para ofrecer deshacer. */
    public LiveData<Evento<List<Producto>>> loteAPapelera() {
        return loteAPapelera;
    }

    /** Producto listo para el ajuste rapido de existencias, ya con datos frescos. */
    public LiveData<Evento<Producto>> ajusteRapido() {
        return ajusteRapido;
    }

    /** Ids seleccionados ahora mismo; vacio cuando no hay modo de seleccion. */
    public LiveData<Set<Integer>> seleccionados() {
        return seleccionados;
    }

    public boolean haySeleccion() {
        return !seleccion.isEmpty();
    }

    /** Marca o desmarca un producto. */
    public void alternarSeleccion(Producto producto) {
        Integer id = producto.getId();
        if (id == null) return;

        if (!seleccion.remove(id)) seleccion.add(id);
        publicarSeleccion();
    }

    /** Marca todo lo que se esta viendo, respetando el filtro y la busqueda. */
    public void seleccionarVisibles() {
        List<Producto> vista = productos.getValue();
        if (vista == null) return;

        for (Producto producto : vista) {
            if (producto.getId() != null) seleccion.add(producto.getId());
        }
        publicarSeleccion();
    }

    public void limpiarSeleccion() {
        if (seleccion.isEmpty()) return;
        seleccion.clear();
        publicarSeleccion();
    }

    /**
     * Los productos marcados, en el orden en que se ven en pantalla.
     *
     * Importa para las etiquetas y el Excel: que salgan en el mismo orden que en la
     * lista hace que el resultado sea comprobable de un vistazo.
     */
    public List<Producto> productosSeleccionados() {
        List<Producto> elegidos = new ArrayList<>();
        List<Producto> vista = productos.getValue();
        if (vista == null) return elegidos;

        for (Producto producto : vista) {
            if (producto.getId() != null && seleccion.contains(producto.getId())) {
                elegidos.add(producto);
            }
        }
        return elegidos;
    }

    /** Cifras de lo marcado, para mostrarlas junto al contador de la barra. */
    public ResumenInventario resumenSeleccion() {
        return ResumenInventario.calcular(productosSeleccionados(),
                Preferencias.obtener().umbralStockBajo());
    }

    private void publicarSeleccion() {
        seleccionados.setValue(Collections.unmodifiableSet(new LinkedHashSet<>(seleccion)));
    }

    // ------------------------------------------------------- acciones en lote

    /**
     * Manda a la papelera todo lo seleccionado.
     *
     * Emite despues lo que de verdad se movio, para poder ofrecer deshacerlo igual
     * que ya se ofrece al enviar un producto suelto.
     */
    public void moverSeleccionAPapelera() {
        ejecutarEnLote(productosSeleccionados(), (producto, callback) ->
                        repositorio.moverAPapelera(producto.getId(), callback),
                movidos -> {
                    if (!movidos.isEmpty()) loteAPapelera.setValue(new Evento<>(movidos));
                });
    }

    public void restaurarSeleccion() {
        ejecutarEnLote(productosSeleccionados(), (producto, callback) ->
                repositorio.restaurar(producto.getId(), callback), null);
    }

    public void eliminarSeleccionDefinitivamente() {
        ejecutarEnLote(productosSeleccionados(), (producto, callback) ->
                repositorio.eliminarDefinitivamente(producto.getId(), callback), null);
    }

    /** Devuelve al inventario un lote que se acababa de mandar a la papelera. */
    public void deshacerLoteAPapelera(List<Producto> productos) {
        if (productos.isEmpty() || Boolean.TRUE.equals(cargando.getValue())) return;

        cargando.setValue(true);
        restaurarSiguiente(new ArrayList<>(productos), 0, new ArrayList<>());
    }

    private void restaurarSiguiente(List<Producto> objetivos, int indice,
                                    List<Producto> devueltos) {
        if (indice >= objetivos.size()) {
            cargando.setValue(false);
            versionLocal++;

            if (!devueltos.isEmpty()) {
                List<Producto> restaurados = new ArrayList<>(origen);
                restaurados.addAll(devueltos);
                origen = Collections.unmodifiableList(restaurados);
                publicarVista();
            }
            return;
        }

        Producto producto = objetivos.get(indice);
        repositorio.restaurar(producto.getId(), new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                devueltos.add(producto);
                restaurarSiguiente(objetivos, indice + 1, devueltos);
            }

            @Override
            public void alFallar(String error) {
                restaurarSiguiente(objetivos, indice + 1, devueltos);
            }
        });
    }

    /**
     * Aplica una operacion a cada producto, uno detras de otro.
     *
     * En cadena y no en paralelo: son varias escrituras seguidas y lanzarlas todas a
     * la vez castiga al servidor sin ganar tiempo real. Un fallo suelto no aborta el
     * resto; al final se informa de cuantos se pudieron y cuantos no.
     */
    private void ejecutarEnLote(List<Producto> objetivos, OperacionEnLote operacion,
                                @Nullable AlTerminarLote alTerminar) {
        if (objetivos.isEmpty() || Boolean.TRUE.equals(cargando.getValue())) return;

        cargando.setValue(true);
        limpiarSeleccion();
        aplicarSiguiente(new ArrayList<>(objetivos), 0, new ArrayList<>(),
                operacion, alTerminar);
    }

    /**
     * @param logrados los que de verdad se guardaron. Se van acumulando en lugar de
     *                 contarlos: un fallo en mitad del lote no puede hacer que se
     *                 quiten de la lista productos que siguen en el servidor.
     */
    private void aplicarSiguiente(List<Producto> objetivos, int indice,
                                  List<Producto> logrados, OperacionEnLote operacion,
                                  @Nullable AlTerminarLote alTerminar) {
        if (indice >= objetivos.size()) {
            cargando.setValue(false);
            versionLocal++;
            quitarDeLaLista(logrados);

            int fallidos = objetivos.size() - logrados.size();
            // Si hay algo que deshacer, ese aviso reemplaza al recuento: dos
            // mensajes seguidos se pisarian y el importante es el que se puede usar.
            if (fallidos > 0) {
                mensaje.setValue(new Evento<>(getApplication().getString(
                        R.string.msg_lote_parcial, logrados.size(), fallidos)));
            } else if (alTerminar == null) {
                mensaje.setValue(new Evento<>(getApplication().getResources()
                        .getQuantityString(R.plurals.msg_lote_hecho,
                                logrados.size(), logrados.size())));
            }

            if (alTerminar != null) alTerminar.hecho(logrados);
            return;
        }

        Producto producto = objetivos.get(indice);
        operacion.ejecutar(producto, new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                logrados.add(producto);
                aplicarSiguiente(objetivos, indice + 1, logrados, operacion, alTerminar);
            }

            @Override
            public void alFallar(String error) {
                aplicarSiguiente(objetivos, indice + 1, logrados, operacion, alTerminar);
            }
        });
    }

    /** Saca de la vista los productos ya procesados, sin volver a descargar todo. */
    private void quitarDeLaLista(List<Producto> procesados) {
        if (procesados.isEmpty()) return;

        List<Producto> restantes = new ArrayList<>(origen);
        restantes.removeAll(procesados);
        origen = Collections.unmodifiableList(restantes);
        publicarVista();
    }

    private interface OperacionEnLote {
        void ejecutar(Producto producto, RespuestaCallback<Void> callback);
    }

    /** Se avisa con los productos que de verdad se procesaron. */
    private interface AlTerminarLote {
        void hecho(List<Producto> logrados);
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

    /**
     * Lo que se esta viendo ahora mismo, ya filtrado y ordenado. Permite actuar
     * sobre el resultado de una busqueda en lugar de sobre el inventario entero.
     */
    public List<Producto> visibles() {
        List<Producto> vista = productos.getValue();
        return vista != null ? vista : Collections.emptyList();
    }

    // ------------------------------------------------------------------ acciones

    /**
     * Descarta todo lo del inventario anterior y empieza de cero.
     *
     * No basta con recrear la Activity: el ViewModel sobrevive a recreate() igual
     * que a una rotacion, asi que la lista, el filtro y la marca de "ya cargado"
     * seguian siendo los del inventario anterior. El resultado era ver los
     * productos de un inventario mientras la barra anunciaba otro.
     */
    public void cambiarDeInventario() {
        detenerSincronizacion();

        // Sube la version local para que una respuesta en vuelo del inventario
        // anterior se descarte al llegar.
        versionLocal++;

        origen = Collections.emptyList();
        cargaInicialHecha = false;
        consulta = "";
        // El filtro no se arrastra: en un catalogo distinto, arrancar viendo solo
        // lo que esta bajo minimos esconde todo lo demas sin explicar por que.
        filtroStock = FiltroStock.TODOS;
        if (!papelera) Preferencias.obtener().guardarFiltroStock(FiltroStock.TODOS);

        seleccion.clear();
        publicarSeleccion();

        productos.setValue(Collections.emptyList());
        resumen.setValue(ResumenInventario.VACIO);
        estadoDatos.setValue(EstadoDatos.AL_DIA);

        cargarSiHaceFalta();
    }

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
                estadoDatos.setValue(EstadoDatos.AL_DIA);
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
                marcarDesconectado();
                // Con datos ya en pantalla el error se calla: salieron de la copia
                // local, y el aviso permanente de "sin conexion" ya lo explica.
                if (origen.isEmpty()) mensaje.setValue(new Evento<>(error));
            }
        });
    }

    public void cambiarOrden(OrdenProducto nuevo) {
        if (orden == nuevo) return;
        orden = nuevo;
        Preferencias.obtener().guardarOrden(nuevo);
        publicarVista();
    }

    public void cambiarFiltroStock(FiltroStock nuevo) {
        if (filtroStock == nuevo) return;
        filtroStock = nuevo;
        if (!papelera) Preferencias.obtener().guardarFiltroStock(nuevo);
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

    /**
     * Pide al servidor el estado actual del producto y abre el ajuste rapido.
     *
     * Se relee a proposito en lugar de usar la copia del listado: sumar cinco sobre
     * una cifra desfasada dejaria un total equivocado, y de paso se obtiene la
     * version de fila con la que detectar que alguien se adelanto.
     */
    public void prepararAjusteRapido(Producto delListado) {
        if (delListado.getId() == null) return;
        if (Boolean.TRUE.equals(cargando.getValue())) return;

        cargando.setValue(true);
        repositorio.obtenerPorId(delListado.getId(), new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto fresco) {
                cargando.setValue(false);
                ajusteRapido.setValue(new Evento<>(fresco));
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    /**
     * Guarda unas existencias nuevas sin tocar el resto de la ficha.
     *
     * Viaja la version de fila del producto: si otra persona lo modifico entre la
     * lectura y este guardado, el servidor responde con un conflicto en lugar de
     * dejar que este ajuste pise el suyo.
     */
    /**
     * @param nota motivo que acompana al movimiento en el historial: entrada,
     *             salida o conteo, segun lo que eligiera el usuario.
     */
    public void ajustarStock(Producto producto, int nuevoStock, @Nullable String nota) {
        if (producto.getId() == null || nuevoStock < 0) return;
        if (nuevoStock == producto.getStock()) return;
        if (Boolean.TRUE.equals(cargando.getValue())) return;

        int anterior = producto.getStock();
        cargando.setValue(true);

        ProductoRequest peticion = ProductoRequest.sinTocarImagen(
                producto.getNombre(), producto.getPrecio(), nuevoStock,
                producto.getDescripcion(), producto.getCodigo(), producto.getRowVersion(),
                new SessionManager(getApplication()).usuario(), nota);

        repositorio.actualizar(producto.getId(), peticion, new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto guardado) {
                cargando.setValue(false);
                if (guardado != null) reemplazarEnLista(guardado);
                versionLocal++;

                mensaje.setValue(new Evento<>(getApplication().getString(
                        R.string.msg_stock_ajustado,
                        producto.getNombre(), anterior, nuevoStock)));
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    /** Sustituye un producto ya presente en la lista, conservando el orden. */
    private void reemplazarEnLista(Producto actualizado) {
        if (actualizado.getId() == null) return;

        List<Producto> copia = new ArrayList<>(origen);
        for (int i = 0; i < copia.size(); i++) {
            if (actualizado.getId().equals(copia.get(i).getId())) {
                copia.set(i, actualizado);
                origen = Collections.unmodifiableList(copia);
                publicarVista();
                return;
            }
        }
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
                estadoDatos.setValue(EstadoDatos.AL_DIA);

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
                // El sondeo es silencioso y no interrumpe, pero si deja constancia
                // de que se esta trabajando con datos guardados.
                marcarDesconectado();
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
