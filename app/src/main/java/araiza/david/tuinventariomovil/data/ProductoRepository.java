package araiza.david.tuinventariomovil.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.data.api.ApiService;
import araiza.david.tuinventariomovil.data.api.ErrorApi;
import araiza.david.tuinventariomovil.data.api.RetrofitClient;
import araiza.david.tuinventariomovil.data.local.InventarioDb;
import araiza.david.tuinventariomovil.data.local.ConteoEntity;
import araiza.david.tuinventariomovil.data.local.ProductoDao;
import araiza.david.tuinventariomovil.data.local.ProductoEntity;
import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.data.model.InventarioRequest;
import araiza.david.tuinventariomovil.data.model.LoginRequest;
import araiza.david.tuinventariomovil.data.model.LoginResponse;
import araiza.david.tuinventariomovil.data.model.MovimientoStock;
import araiza.david.tuinventariomovil.data.model.PaginaProductos;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ProductoRequest;
import araiza.david.tuinventariomovil.data.model.VersionInventario;
import araiza.david.tuinventariomovil.util.AppExecutors;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Unica puerta de entrada a los datos del inventario.
 *
 * Funciona contra la copia local: la pantalla se pinta con lo que hay guardado y la
 * red solo sirve para ponerlo al dia. Asi la app abre al instante y sigue siendo
 * consultable sin cobertura, en vez de quedarse en blanco esperando al servidor.
 *
 * Antes cada comprobacion descargaba el inventario entero con las fotos dentro.
 * Ahora primero se pregunta por una firma de unas decenas de bytes y solo se baja
 * la lista cuando esa firma no coincide con la de la copia local.
 */
public final class ProductoRepository {

    /** Productos por peticion. El servidor no sirve mas de 500 de una vez. */
    private static final int TAMANO_PAGINA = 200;

    /** Tope de paginas por sincronizacion, por si el servidor devolviera basura. */
    private static final int PAGINAS_MAXIMAS = 50;

    private static final String CLAVE_ACTIVOS = "activos";
    private static final String CLAVE_PAPELERA = "papelera";

    private static volatile ProductoRepository instancia;

    private final ProductoDao dao;

    private ProductoRepository(Context context) {
        this.dao = InventarioDb.obtener(context).productos();
    }

    public static void inicializar(@NonNull Context context) {
        if (instancia == null) {
            synchronized (ProductoRepository.class) {
                if (instancia == null) {
                    instancia = new ProductoRepository(context);
                }
            }
        }
    }

    public static ProductoRepository obtener() {
        ProductoRepository local = instancia;
        if (local == null) {
            throw new IllegalStateException(
                    "ProductoRepository.inicializar() debe llamarse en Application.onCreate()");
        }
        return local;
    }

    /**
     * Se pide en cada llamada en lugar de guardarse: al cambiar la direccion del
     * servidor desde los ajustes, RetrofitClient rehace el cliente y el repositorio
     * debe usar el nuevo.
     */
    private ApiService api() {
        return RetrofitClient.api();
    }

    /** Resultado de una sincronizacion. */
    public interface SincronizacionCallback {

        /**
         * @param productos lista nueva, o {@code null} si el servidor confirmo que
         *                  no habia cambios y la copia local sigue valiendo.
         */
        void alCompletar(@Nullable List<Producto> productos);

        void alFallar(String mensaje);
    }

    // ------------------------------------------------------------------ lectura

    /**
     * Entrega lo que haya guardado en el movil, sin tocar la red. Es lo primero que
     * se pinta al abrir una pantalla.
     */
    public void cargarLocal(boolean papelera, @NonNull RespuestaCallback<List<Producto>> callback) {
        int inventario = inventario();
        AppExecutors.enSegundoPlano(() -> {
            List<Producto> guardados =
                    ProductoEntity.aModelos(dao.porListado(inventario, papelera));
            List<Producto> resultado = Collections.unmodifiableList(guardados);
            AppExecutors.enHiloPrincipal(() -> callback.alCompletar(resultado));
        });
    }

    /**
     * Pone al dia la copia local.
     *
     * @param forzar descarga aunque la firma no haya cambiado (tirar para refrescar).
     */
    public void sincronizar(boolean papelera, boolean forzar,
                            @NonNull SincronizacionCallback callback) {
        int inventario = inventario();

        // Preguntar por el inventario 0 solo puede devolver 404. Mejor un mensaje
        // claro que una cascada de errores del servidor.
        if (inventario == Preferencias.SIN_INVENTARIO) {
            callback.alFallar("Todavia no se ha elegido inventario.");
            return;
        }

        api().obtenerVersion(inventario).enqueue(new Callback<VersionInventario>() {
            @Override
            public void onResponse(@NonNull Call<VersionInventario> llamada,
                                   @NonNull Response<VersionInventario> respuesta) {
                if (!respuesta.isSuccessful() || respuesta.body() == null) {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                    return;
                }

                String firmaRemota = respuesta.body().firma();
                String clave = clave(inventario, papelera);

                AppExecutors.enSegundoPlano(() -> {
                    String firmaLocal = dao.firma(clave);
                    boolean alDia = !forzar
                            && firmaLocal != null
                            && firmaLocal.equals(firmaRemota);

                    AppExecutors.enHiloPrincipal(() -> {
                        if (alDia) {
                            callback.alCompletar(null);
                        } else {
                            descargarPaginas(inventario, papelera, firmaRemota, callback);
                        }
                    });
                });
            }

            @Override
            public void onFailure(@NonNull Call<VersionInventario> llamada,
                                  @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        });
    }

    /**
     * Busca un producto concreto. Si el servidor no responde se recurre a la copia
     * local, para que abrir una ficha sin cobertura siga funcionando.
     */
    public void obtenerPorId(Integer id, @NonNull RespuestaCallback<Producto> callback) {
        api().obtenerProductoPorId(id).enqueue(new Callback<Producto>() {
            @Override
            public void onResponse(@NonNull Call<Producto> llamada,
                                   @NonNull Response<Producto> respuesta) {
                if (respuesta.isSuccessful() && respuesta.body() != null) {
                    Producto dato = respuesta.body();
                    AppExecutors.enSegundoPlano(() -> dao.guardarUno(ProductoEntity.desde(dato)));
                    callback.alCompletar(dato);
                } else {
                    // Un 404 es una respuesta valida del servidor: el producto ya no
                    // existe y la copia local esta obsoleta, no hay que recurrir a ella.
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Producto> llamada, @NonNull Throwable t) {
                String error = ErrorApi.deFallo(t);
                AppExecutors.enSegundoPlano(() -> {
                    ProductoEntity guardado = dao.porId(id != null ? id : 0);
                    AppExecutors.enHiloPrincipal(() -> {
                        if (guardado != null) {
                            callback.alCompletar(guardado.aModelo());
                        } else {
                            callback.alFallar(error);
                        }
                    });
                });
            }
        });
    }

    /**
     * Historial de existencias de un producto.
     *
     * No se guarda en local: es informacion de consulta puntual y cachearla
     * obligaria a invalidarla en cada escritura para poco beneficio.
     */
    public void obtenerMovimientos(Integer id, int limite,
                                   @NonNull RespuestaCallback<List<MovimientoStock>> callback) {
        api().obtenerMovimientos(id, limite).enqueue(new Callback<List<MovimientoStock>>() {
            @Override
            public void onResponse(@NonNull Call<List<MovimientoStock>> llamada,
                                   @NonNull Response<List<MovimientoStock>> respuesta) {
                if (respuesta.isSuccessful() && respuesta.body() != null) {
                    callback.alCompletar(Collections.unmodifiableList(
                            new ArrayList<>(respuesta.body())));
                } else {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<MovimientoStock>> llamada,
                                  @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        });
    }

    /**
     * Descarga el inventario activo bloqueando el hilo actual.
     *
     * Solo para el trabajo en segundo plano, que ya corre en su propio hilo y
     * necesita el resultado antes de decidir si avisa. El resto de la app usa la
     * version con callback.
     *
     * @return la lista, o null si el servidor no respondio.
     */
    @Nullable
    public List<Producto> listarBloqueante() {
        List<Producto> acumulado = new ArrayList<>();

        try {
            for (int pagina = 1; pagina <= PAGINAS_MAXIMAS; pagina++) {
                Response<PaginaProductos> respuesta =
                        api().obtenerProductos(inventario(), pagina, TAMANO_PAGINA).execute();

                if (!respuesta.isSuccessful() || respuesta.body() == null) return null;

                PaginaProductos cuerpo = respuesta.body();
                acumulado.addAll(cuerpo.items());
                if (!cuerpo.hayMas()) break;
            }
        } catch (IOException e) {
            // Sin conexion no hay nada que avisar; se reintentara en la proxima vuelta.
            return null;
        }

        return Collections.unmodifiableList(acumulado);
    }

    // -------------------------------------------------------------- inventarios

    /**
     * Se asegura de que hay un inventario elegido antes de pedir nada mas.
     *
     * Sin esto la app arrancaria preguntando por el inventario 0, que no existe, y
     * el servidor responderia 404 a todo. Pasa en el primer arranque tras la
     * actualizacion, cuando todavia no se ha guardado ninguno.
     */
    public void asegurarInventarioActivo(@NonNull RespuestaCallback<Inventario> callback) {
        Preferencias preferencias = Preferencias.obtener();

        if (preferencias.inventarioActivo() != Preferencias.SIN_INVENTARIO) {
            callback.alCompletar(new Inventario(preferencias.inventarioActivo(),
                    preferencias.nombreInventarioActivo()));
            return;
        }

        obtenerInventarios(new RespuestaCallback<List<Inventario>>() {
            @Override
            public void alCompletar(List<Inventario> lista) {
                if (lista.isEmpty()) {
                    callback.alFallar("El servidor no tiene ningun inventario.");
                    return;
                }
                Inventario primero = lista.get(0);
                preferencias.guardarInventarioActivo(primero.getId(), primero.getNombre());
                callback.alCompletar(primero);
            }

            @Override
            public void alFallar(String error) {
                callback.alFallar(error);
            }
        });
    }

    public void obtenerInventarios(@NonNull RespuestaCallback<List<Inventario>> callback) {
        api().obtenerInventarios().enqueue(new Callback<List<Inventario>>() {
            @Override
            public void onResponse(@NonNull Call<List<Inventario>> llamada,
                                   @NonNull Response<List<Inventario>> respuesta) {
                if (respuesta.isSuccessful() && respuesta.body() != null) {
                    callback.alCompletar(Collections.unmodifiableList(
                            new ArrayList<>(respuesta.body())));
                } else {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Inventario>> llamada,
                                  @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        });
    }

    public void crearInventario(String nombre, @NonNull RespuestaCallback<Inventario> callback) {
        api().crearInventario(new InventarioRequest(nombre))
                .enqueue(new Callback<Inventario>() {
                    @Override
                    public void onResponse(@NonNull Call<Inventario> llamada,
                                           @NonNull Response<Inventario> respuesta) {
                        if (respuesta.isSuccessful() && respuesta.body() != null) {
                            callback.alCompletar(respuesta.body());
                        } else {
                            callback.alFallar(ErrorApi.deRespuesta(respuesta));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Inventario> llamada,
                                          @NonNull Throwable t) {
                        callback.alFallar(ErrorApi.deFallo(t));
                    }
                });
    }

    public void renombrarInventario(int id, String nombre,
                                    @NonNull RespuestaCallback<Void> callback) {
        api().renombrarInventario(id, new InventarioRequest(nombre))
                .enqueue(nuevoCallbackMutacion(callback));
    }

    public void eliminarInventario(int id, @NonNull RespuestaCallback<Void> callback) {
        api().eliminarInventario(id).enqueue(nuevoCallbackMutacion(callback));
    }

    /**
     * Olvida lo guardado de un inventario. Se usa al borrarlo, para que su copia
     * local no quede ocupando espacio ni pueda reaparecer.
     */
    public void olvidarInventario(int id) {
        AppExecutors.enSegundoPlano(() -> {
            dao.borrarListado(id, false);
            dao.borrarListado(id, true);
            dao.borrarFirma(clave(id, false));
            dao.borrarFirma(clave(id, true));
        });
    }

    // ---------------------------------------------------------------- escritura

    public void crear(ProductoRequest producto, @NonNull RespuestaCallback<Producto> callback) {
        api().crearProducto(producto).enqueue(nuevoCallbackMutacion(callback));
    }

    public void actualizar(Integer id, ProductoRequest producto,
                           @NonNull RespuestaCallback<Producto> callback) {
        api().actualizarProducto(id, producto).enqueue(nuevoCallbackMutacion(callback));
    }

    public void moverAPapelera(Integer id, @NonNull RespuestaCallback<Void> callback) {
        api().moverAPapelera(id).enqueue(nuevoCallbackMutacion(callback));
    }

    public void restaurar(Integer id, @NonNull RespuestaCallback<Void> callback) {
        api().restaurarProducto(id).enqueue(nuevoCallbackMutacion(callback));
    }

    public void eliminarDefinitivamente(Integer id, @NonNull RespuestaCallback<Void> callback) {
        api().eliminarDefinitivamente(id).enqueue(nuevoCallbackMutacion(callback));
    }

    public void login(String usuario, String password,
                      @NonNull RespuestaCallback<LoginResponse> callback) {
        api().validarLogin(new LoginRequest(usuario, password))
                .enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<LoginResponse> llamada,
                                           @NonNull Response<LoginResponse> respuesta) {
                        if (respuesta.isSuccessful() && respuesta.body() != null) {
                            callback.alCompletar(respuesta.body());
                        } else {
                            callback.alFallar(ErrorApi.deRespuesta(respuesta));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<LoginResponse> llamada,
                                          @NonNull Throwable t) {
                        callback.alFallar(ErrorApi.deFallo(t));
                    }
                });
    }

    /** Resultado de buscar en la copia local, donde "no hay" es una respuesta valida. */
    public interface BusquedaLocal {
        void alTerminar(@Nullable Producto encontrado);
    }

    /**
     * Busca un codigo de barras en la copia local.
     *
     * Se consulta en el movil y no en el servidor porque tiene que responder
     * mientras el usuario teclea, sin una peticion por pulsacion y sin depender de
     * que haya cobertura.
     */
    public void buscarPorCodigoLocal(@Nullable String codigo, @NonNull BusquedaLocal callback) {
        String limpio = codigo != null ? codigo.trim() : "";
        if (limpio.isEmpty()) {
            callback.alTerminar(null);
            return;
        }

        int inventario = inventario();
        AppExecutors.enSegundoPlano(() -> {
            ProductoEntity encontrado = dao.porCodigo(inventario, limpio);
            Producto producto = encontrado != null ? encontrado.aModelo() : null;
            AppExecutors.enHiloPrincipal(() -> callback.alTerminar(producto));
        });
    }

    /**
     * Comprueba que el servidor responde y devuelve su resumen del inventario.
     * Se usa en los ajustes para probar la direccion configurada.
     */
    public void comprobarConexion(@NonNull RespuestaCallback<VersionInventario> callback) {
        int inventario = inventario();

        api().obtenerVersion(inventario).enqueue(new Callback<VersionInventario>() {
            @Override
            public void onResponse(@NonNull Call<VersionInventario> llamada,
                                   @NonNull Response<VersionInventario> respuesta) {
                if (respuesta.isSuccessful() && respuesta.body() != null) {
                    callback.alCompletar(respuesta.body());
                } else {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                }
            }

            @Override
            public void onFailure(@NonNull Call<VersionInventario> llamada,
                                  @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        });
    }

    /**
     * Cuando se sincronizo por ultima vez ese listado; 0 si nunca se consiguio.
     * Sirve para decirle al usuario que antiguedad tiene lo que esta viendo.
     */
    public void ultimaSincronizacion(boolean papelera, @NonNull AlConsultarInstante callback) {
        int inventario = inventario();
        AppExecutors.enSegundoPlano(() -> {
            long instante = dao.instante(clave(inventario, papelera));
            AppExecutors.enHiloPrincipal(() -> callback.alTerminar(instante));
        });
    }

    public interface AlConsultarInstante {
        void alTerminar(long instante);
    }

    /** Olvida las firmas: la proxima sincronizacion volvera a descargar los listados. */
    public void invalidarCache() {
        AppExecutors.enSegundoPlano(dao::borrarFirmas);
    }

    // ------------------------------------------------------ recuento a medias

    /**
     * Guarda el recuento en curso.
     *
     * Se reescribe entero en cada cambio en lugar de llevar un diario de
     * modificaciones: son unas pocas decenas de filas y asi el estado guardado
     * siempre coincide con el de la pantalla.
     */
    public void guardarConteo(@NonNull List<ConteoEntity> lineas) {
        int inventario = inventario();
        List<ConteoEntity> copia = new ArrayList<>(lineas);
        // El inventario se sella aqui y no en quien llama: es el repositorio el que
        // sabe con cual se esta trabajando, y olvidarlo dejaria el recuento
        // colgando de ninguno.
        for (ConteoEntity linea : copia) {
            linea.inventarioId = inventario;
        }
        AppExecutors.enSegundoPlano(() -> dao.reemplazarConteo(inventario, copia));
    }

    /**
     * Recupera el recuento guardado, emparejado con los productos que sigan
     * existiendo. Los que se hayan borrado mientras tanto se descartan.
     */
    public void cargarConteo(@NonNull ConteoCallback callback) {
        int inventario = inventario();

        AppExecutors.enSegundoPlano(() -> {
            List<ConteoEntity> guardadas = dao.conteoGuardado(inventario);
            List<LineaGuardada> lineas = new ArrayList<>(guardadas.size());

            for (ConteoEntity guardada : guardadas) {
                ProductoEntity producto = dao.porId(guardada.productoId);
                // Solo las lineas del inventario en el que se esta: un recuento
                // hecho en otro almacen no tiene nada que ver con este, y
                // mostrarlo llevaria a corregir las existencias equivocadas.
                if (producto != null && producto.inventarioId == inventario) {
                    lineas.add(new LineaGuardada(producto.aModelo(), guardada.contado));
                }
            }

            List<LineaGuardada> resultado = Collections.unmodifiableList(lineas);
            AppExecutors.enHiloPrincipal(() -> callback.alCargar(resultado));
        });
    }

    /** Descarta el recuento del inventario activo; los de los demas siguen ahi. */
    public void borrarConteo() {
        int inventario = inventario();
        AppExecutors.enSegundoPlano(() -> dao.borrarConteo(inventario));
    }

    public interface ConteoCallback {
        void alCargar(@NonNull List<LineaGuardada> lineas);
    }

    /** Un producto del recuento guardado con lo que se llevaba contado. */
    public static final class LineaGuardada {

        private final Producto producto;
        private final int contado;

        LineaGuardada(Producto producto, int contado) {
            this.producto = producto;
            this.contado = contado;
        }

        public Producto producto() {
            return producto;
        }

        public int contado() {
            return contado;
        }
    }

    /** Vacia la copia local. Se llama al cerrar sesion. */
    public void limpiar() {
        AppExecutors.enSegundoPlano(() -> {
            dao.borrarTodo();
            dao.borrarFirmas();
            // Un recuento a medias es de quien lo empezo; no debe seguir ahi para
            // el siguiente que entre, en ningun inventario.
            dao.borrarTodosLosConteos();
        });
    }

    // ------------------------------------------------------------------ interno

    /**
     * Clave de la firma guardada. Lleva el inventario dentro porque cada uno tiene
     * la suya: con una clave compartida, al cambiar de inventario la app creeria
     * estar al dia y mostraria la lista del anterior.
     */
    private static String clave(int inventario, boolean papelera) {
        return (papelera ? CLAVE_PAPELERA : CLAVE_ACTIVOS) + ":" + inventario;
    }

    /** Inventario con el que se esta trabajando ahora mismo. */
    private int inventario() {
        return Preferencias.obtener().inventarioActivo();
    }

    /**
     * Descarga el listado pagina a pagina y lo guarda en local.
     *
     * La firma se anota solo al terminar: si la descarga se corta a la mitad, la
     * copia local queda marcada como desfasada y el siguiente intento la rehace.
     */
    private void descargarPaginas(int inventario, boolean papelera, String firma,
                                  SincronizacionCallback callback) {
        List<Producto> acumulado = new ArrayList<>();
        pedirPagina(inventario, papelera, 1, acumulado, firma, callback);
    }

    private void pedirPagina(int inventario, boolean papelera, int pagina,
                             List<Producto> acumulado, String firma,
                             SincronizacionCallback callback) {
        Call<PaginaProductos> llamada = papelera
                ? api().obtenerProductosEnPapelera(inventario, pagina, TAMANO_PAGINA)
                : api().obtenerProductos(inventario, pagina, TAMANO_PAGINA);

        llamada.enqueue(new Callback<PaginaProductos>() {
            @Override
            public void onResponse(@NonNull Call<PaginaProductos> call,
                                   @NonNull Response<PaginaProductos> respuesta) {
                if (!respuesta.isSuccessful() || respuesta.body() == null) {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                    return;
                }

                PaginaProductos cuerpo = respuesta.body();
                acumulado.addAll(cuerpo.items());

                if (cuerpo.hayMas() && pagina < PAGINAS_MAXIMAS) {
                    pedirPagina(inventario, papelera, pagina + 1, acumulado, firma, callback);
                    return;
                }

                guardarYEntregar(inventario, papelera, acumulado, firma, callback);
            }

            @Override
            public void onFailure(@NonNull Call<PaginaProductos> call, @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        });
    }

    private void guardarYEntregar(int inventario, boolean papelera, List<Producto> productos,
                                  String firma, SincronizacionCallback callback) {
        List<Producto> resultado = Collections.unmodifiableList(new ArrayList<>(productos));

        AppExecutors.enSegundoPlano(() -> {
            dao.reemplazarListado(inventario, papelera, ProductoEntity.desde(resultado),
                    clave(inventario, papelera), firma, System.currentTimeMillis());
            AppExecutors.enHiloPrincipal(() -> callback.alCompletar(resultado));
        });
    }

    private <T> Callback<T> nuevoCallbackMutacion(RespuestaCallback<T> callback) {
        return new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> llamada, @NonNull Response<T> respuesta) {
                if (respuesta.isSuccessful()) {
                    // La escritura cambia la firma del servidor de todas formas;
                    // olvidar la local evita que un sondeo en vuelo la de por buena.
                    invalidarCache();
                    callback.alCompletar(respuesta.body());
                } else {
                    callback.alFallar(ErrorApi.deRespuesta(respuesta));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> llamada, @NonNull Throwable t) {
                callback.alFallar(ErrorApi.deFallo(t));
            }
        };
    }
}
