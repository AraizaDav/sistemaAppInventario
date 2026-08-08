package araiza.david.tuinventariomovil.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.SearchView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.CambiosInventario;
import araiza.david.tuinventariomovil.data.model.EstadoDatos;
import araiza.david.tuinventariomovil.data.model.FiltroStock;
import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.data.model.OrdenProducto;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ResumenInventario;
import araiza.david.tuinventariomovil.databinding.ActivityListadoBinding;
import araiza.david.tuinventariomovil.ui.adapter.ProductoAdapter;
import araiza.david.tuinventariomovil.util.Descargas;
import araiza.david.tuinventariomovil.util.EtiquetasPdf;
import araiza.david.tuinventariomovil.util.ExportadorExcel;
import araiza.david.tuinventariomovil.util.ListaFaltantes;
import araiza.david.tuinventariomovil.util.ResumenProductos;
import araiza.david.tuinventariomovil.util.TiempoRelativo;
import araiza.david.tuinventariomovil.util.Ui;

/**
 * Comportamiento comun de las tres pantallas de listado (administrador, usuario y
 * papelera): toolbar, buscador, escaner, orden, filtros, resumen y estado vacio.
 *
 * Antes cada Activity repetia este codigo casi identico; cualquier arreglo habia
 * que aplicarlo tres veces.
 */
public abstract class ListadoActivity extends AppCompatActivity
        implements ProductoAdapter.Acciones {

    protected ActivityListadoBinding vista;
    protected InventarioViewModel modelo;
    protected SessionManager sesion;
    protected Preferencias preferencias;

    private ProductoAdapter adaptador;

    /** true mientras corre un refresco pedido a mano, para confirmarlo al acabar. */
    private boolean esperandoRefrescoManual;

    /**
     * El aviso de existencias se da una sola vez por visita a la pantalla. Repetirlo
     * en cada sincronizacion lo convertiria en ruido y acabaria ignorandose.
     */
    private boolean avisoDeExistenciasDado;

    private final ActivityResultLauncher<ScanOptions> escaner =
            registerForActivityResult(new ScanContract(), this::alEscanear);

    /**
     * Vuelta de la pantalla de inventarios. Si se cambio de inventario hay que
     * rehacerlo todo: seguir mostrando los productos del anterior seria la peor
     * forma de enterarse del cambio.
     */
    private final ActivityResultLauncher<Intent> selectorInventario =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    resultado -> {
                        Intent datos = resultado.getData();
                        boolean cambio = datos != null
                                && datos.getBooleanExtra(InventariosActivity.EXTRA_CAMBIO, false);
                        if (cambio) reiniciarPorCambioDeInventario();
                    });

    /** Barra contextual mientras hay productos marcados. */
    @Nullable
    private ActionMode modoSeleccion;

    /** Descarga que espera al permiso de almacenamiento en Android 9 y anteriores. */
    @Nullable
    private Runnable descargaPendiente;

    private final ActivityResultLauncher<String> permisoAlmacenamiento =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    concedido -> {
                        Runnable pendiente = descargaPendiente;
                        descargaPendiente = null;
                        if (Boolean.TRUE.equals(concedido) && pendiente != null) {
                            pendiente.run();
                        } else {
                            Ui.aviso(vista.getRoot(),
                                    getString(R.string.msg_sin_permiso_descarga));
                        }
                    });

    // ---------------------------------------------------------- configuracion

    @StringRes
    protected abstract int tituloPantalla();

    @StringRes
    protected abstract int hintBusqueda();

    @StringRes
    protected abstract int mensajeVacio();

    protected abstract ProductoAdapter.Modo modoAdaptador();

    /** La papelera trabaja sobre el listado de eliminados. */
    protected boolean esPapelera() {
        return false;
    }

    protected boolean mostrarBotonAgregar() {
        return false;
    }

    protected boolean mostrarFlechaAtras() {
        return false;
    }

    protected boolean mostrarOpcionPapelera() {
        return false;
    }

    protected boolean mostrarAjustes() {
        return true;
    }

    /** El resumen y los filtros de existencias no aplican en la papelera. */
    protected boolean mostrarResumen() {
        return true;
    }

    protected boolean permitirExportar() {
        return false;
    }

    // ------------------------------------------------------------ ciclo de vida

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityListadoBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        sesion = new SessionManager(this);
        if (!sesion.haySesion()) {
            volverAlLogin();
            return;
        }
        preferencias = Preferencias.obtener();

        modelo = new ViewModelProvider(this,
                new InventarioViewModel.Factory(getApplication(), esPapelera()))
                .get(InventarioViewModel.class);

        prepararToolbar();
        prepararLista();
        prepararBusqueda();
        prepararAcciones();
        prepararFiltros();
        observarModelo();

        arrancarCarga();

        if (savedInstanceState == null) atenderAccesoDirecto();
    }

    /**
     * Ejecuta lo que se pidio desde el acceso directo del lanzador.
     *
     * Solo en la primera creacion: repetirlo tras una rotacion volveria a abrir el
     * lector encima de lo que el usuario estuviera haciendo.
     */
    private void atenderAccesoDirecto() {
        String accion = getIntent().getStringExtra(Splash.EXTRA_ACCION);
        if (accion == null) return;
        // Se consume para que no vuelva a dispararse al regresar a esta pantalla.
        getIntent().removeExtra(Splash.EXTRA_ACCION);

        if (Splash.ACCION_ESCANEAR.equals(accion)) {
            lanzarEscaner();
        } else if (Splash.ACCION_CONTEO.equals(accion) && permitirExportar()) {
            startActivity(new Intent(this, ConteoActivity.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Vuelve a consultar al servidor solo si la copia en memoria caduco o si
        // se creo o edito un producto mientras estabamos fuera. Sin inventario
        // elegido no hay nada que pedir todavia.
        if (preferencias.inventarioActivo() != Preferencias.SIN_INVENTARIO) {
            modelo.cargar(false);
        }
        // El umbral de stock bajo puede haber cambiado en los ajustes.
        modelo.refrescarSiCambioElUmbral();
        // Solo se vigila el servidor mientras la pantalla esta a la vista.
        modelo.iniciarSincronizacion();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (modelo != null) modelo.detenerSincronizacion();
    }

    // ------------------------------------------------------------------ montaje

    private void prepararToolbar() {
        setSupportActionBar(vista.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        vista.toolbarTitulo.setText(tituloPantalla());
        pintarInventarioActivo();

        if (mostrarFlechaAtras()) {
            vista.toolbar.setNavigationIcon(R.drawable.ic_flecha_atras);
            vista.toolbar.setNavigationContentDescription(R.string.desc_regresar);
            vista.toolbar.setNavigationOnClickListener(v -> finish());
        }
    }

    /**
     * Empieza a cargar, resolviendo antes el inventario si hace falta.
     *
     * En el primer arranque tras la actualizacion todavia no hay ninguno elegido, y
     * salir a pedir productos sin el solo daria errores.
     */
    private void arrancarCarga() {
        if (preferencias.inventarioActivo() != Preferencias.SIN_INVENTARIO) {
            modelo.cargarSiHaceFalta();
            return;
        }

        vista.progressBar.setVisibility(View.VISIBLE);
        ProductoRepository.obtener().asegurarInventarioActivo(
                new RespuestaCallback<Inventario>() {
                    @Override
                    public void alCompletar(Inventario inventario) {
                        if (isFinishing() || isDestroyed()) return;
                        pintarInventarioActivo();
                        modelo.cargarSiHaceFalta();
                    }

                    @Override
                    public void alFallar(String error) {
                        if (isFinishing() || isDestroyed()) return;
                        vista.progressBar.setVisibility(View.GONE);
                        Ui.aviso(vista.getRoot(), error);
                    }
                });
    }

    /**
     * Deja claro en que inventario se esta.
     *
     * Con varios catalogos, una pantalla que solo dice "ADMINISTRADOR" no permite
     * saber a cual pertenecen los productos que se ven, y equivocarse de inventario
     * al dar de alta o al ajustar existencias es facil y silencioso.
     */
    private void pintarInventarioActivo() {
        String nombre = preferencias.nombreInventarioActivo();
        vista.toolbarSubtitulo.setVisibility(nombre.isEmpty() ? View.GONE : View.VISIBLE);
        vista.toolbarSubtitulo.setText(nombre);
    }

    /**
     * Rehace la pantalla tras cambiar de inventario: se descarta lo que hubiera en
     * memoria y se vuelve a cargar desde cero.
     */
    private void reiniciarPorCambioDeInventario() {
        pintarInventarioActivo();
        Ui.aviso(vista.getRoot(), getString(R.string.inventario_cambiado,
                preferencias.nombreInventarioActivo()));
        // Recrear la Activity es lo mas seguro: el ViewModel guarda la lista, la
        // seleccion y el sondeo del inventario anterior, y limpiarlos a mano uno a
        // uno es justo donde se olvida alguno.
        recreate();
    }

    private void prepararLista() {
        adaptador = new ProductoAdapter(modoAdaptador(), this);

        RecyclerView lista = vista.listaProductos;
        lista.setAdapter(adaptador);
        lista.setItemViewCacheSize(12);
        if (lista.getItemAnimator() instanceof DefaultItemAnimator) {
            // Sin esto, refrescar la lista hace parpadear cada fila.
            ((DefaultItemAnimator) lista.getItemAnimator()).setSupportsChangeAnimations(false);
        }
        aplicarDisposicion(preferencias.vistaCuadricula());

        vista.swipeRefresh.setColorSchemeResources(R.color.blue_brand);
        vista.swipeRefresh.setOnRefreshListener(() -> {
            // Se recuerda que el refresco lo pidio el usuario para poder confirmarselo
            // al terminar; antes se quedaba sin respuesta visible.
            esperandoRefrescoManual = true;
            modelo.cargar(true);
        });
    }

    private void aplicarDisposicion(boolean cuadricula) {
        vista.listaProductos.setLayoutManager(cuadricula
                ? new GridLayoutManager(this, getResources().getInteger(R.integer.columnas_cuadricula))
                : new LinearLayoutManager(this));
        adaptador.setCompacto(cuadricula);
    }

    private void prepararBusqueda() {
        vista.buscarProductos.setQueryHint(getString(hintBusqueda()));
        vista.buscarProductos.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String consulta) {
                vista.buscarProductos.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String texto) {
                modelo.buscar(texto);
                return true;
            }
        });
    }

    private void prepararAcciones() {
        vista.btnEscanear.setOnClickListener(v -> lanzarEscaner());

        vista.btnAgregarProducto.setVisibility(
                mostrarBotonAgregar() ? View.VISIBLE : View.GONE);
    }

    private void prepararFiltros() {
        vista.barraResumen.setVisibility(mostrarResumen() ? View.VISIBLE : View.GONE);
        if (!mostrarResumen()) return;

        vista.grupoFiltroStock.setOnCheckedStateChangeListener((grupo, marcados) -> {
            if (marcados.isEmpty()) {
                // ChipGroup permite desmarcar el ultimo chip: se vuelve a "Todos".
                vista.chipTodos.setChecked(true);
                return;
            }
            int id = marcados.get(0);
            FiltroStock filtro;
            if (id == R.id.chipStockBajo) {
                filtro = FiltroStock.BAJO;
            } else if (id == R.id.chipAgotados) {
                filtro = FiltroStock.AGOTADO;
            } else {
                filtro = FiltroStock.TODOS;
            }
            modelo.cambiarFiltroStock(filtro);
        });
    }

    private void observarModelo() {
        modelo.productos().observe(this, this::mostrarProductos);
        modelo.resumen().observe(this, this::pintarResumen);

        modelo.cargando().observe(this, cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            // La rueda central solo aparece cuando no hay nada que mostrar todavia;
            // si ya hay lista, el indicador es el del swipe.
            boolean listaVacia = adaptador.getItemCount() == 0;
            vista.progressBar.setVisibility(activo && listaVacia ? View.VISIBLE : View.GONE);
            if (!activo) {
                vista.swipeRefresh.setRefreshing(false);
                if (esperandoRefrescoManual) {
                    esperandoRefrescoManual = false;
                    Ui.aviso(vista.getRoot(), getString(R.string.msg_inventario_actualizado));
                }
            }
        });

        modelo.mensaje().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });

        modelo.enviadoAPapelera().observe(this, evento -> {
            Producto producto = evento != null ? evento.consumir() : null;
            if (producto != null) ofrecerDeshacer(producto);
        });

        modelo.estadoDatos().observe(this, this::pintarEstadoDeConexion);

        modelo.seleccionados().observe(this, this::alCambiarLaSeleccion);

        modelo.loteAPapelera().observe(this, evento -> {
            List<Producto> movidos = evento != null ? evento.consumir() : null;
            if (movidos != null) ofrecerDeshacerLote(movidos);
        });

        modelo.cambiosRemotos().observe(this, evento -> {
            CambiosInventario cambios = evento != null ? evento.consumir() : null;
            if (cambios != null) avisarDeCambiosRemotos(cambios);
        });
    }

    /**
     * Muestra si lo que hay en pantalla sale de la copia guardada.
     *
     * Es un aviso permanente y sin boton: no hay nada que el usuario pueda hacer
     * salvo saberlo. Lo importante no es que falle la red, sino la antiguedad de lo
     * que esta leyendo, porque decidir sobre un inventario de hace horas creyendolo
     * actual es peor que no verlo.
     */
    private void pintarEstadoDeConexion(@Nullable EstadoDatos estado) {
        if (estado == null || !estado.desconectado()) {
            vista.bannerConexion.setVisibility(View.GONE);
            return;
        }

        vista.bannerConexion.setVisibility(View.VISIBLE);
        vista.bannerConexion.setText(estado.sabeCuando()
                ? getString(R.string.conexion_sin_red, antiguedad(estado.ultimoExito()))
                : getString(R.string.conexion_sin_red_sin_fecha));
    }

    private String antiguedad(long instante) {
        return TiempoRelativo.describir(instante, System.currentTimeMillis(),
                new TiempoRelativo.Plantilla(
                        getString(R.string.tiempo_recien),
                        getString(R.string.tiempo_minutos),
                        getString(R.string.tiempo_horas),
                        getString(R.string.tiempo_dias)));
    }

    /**
     * Avisa de lo que otra persona acaba de tocar. La lista ya se actualizo sola;
     * el mensaje solo explica por que ha cambiado bajo los pies del usuario.
     */
    private void avisarDeCambiosRemotos(CambiosInventario cambios) {
        Producto unico = cambios.unico();
        String texto;

        if (unico != null) {
            switch (cambios.tipoUnico()) {
                case NUEVO:
                    texto = getString(R.string.sync_producto_nuevo, unico.getNombre());
                    break;
                case ELIMINADO:
                    texto = getString(R.string.sync_producto_eliminado, unico.getNombre());
                    break;
                case MODIFICADO:
                default:
                    texto = getString(R.string.sync_producto_modificado, unico.getNombre());
                    break;
            }
        } else {
            texto = getResources().getQuantityString(
                    R.plurals.sync_varios_cambios, cambios.total(), cambios.total());
        }

        Snackbar.make(vista.getRoot(), texto, Snackbar.LENGTH_LONG).show();
    }

    /**
     * Igual que al enviar un producto suelto, un lote enviado por error se revierte
     * desde el propio aviso; es justo donde mas duele equivocarse.
     */
    private void ofrecerDeshacerLote(List<Producto> movidos) {
        Snackbar.make(vista.getRoot(),
                        getString(R.string.msg_lote_a_papelera, movidos.size()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.accion_deshacer,
                        v -> modelo.deshacerLoteAPapelera(movidos))
                .show();
    }

    /** Un borrado accidental se revierte desde el propio aviso. */
    private void ofrecerDeshacer(Producto producto) {
        Snackbar.make(vista.getRoot(), R.string.msg_producto_a_papelera, Snackbar.LENGTH_LONG)
                .setAction(R.string.accion_deshacer, v -> modelo.deshacerEnvioAPapelera(producto))
                .show();
    }

    private void mostrarProductos(List<Producto> productos) {
        adaptador.submitList(productos, () -> {
            boolean vacio = productos.isEmpty();
            vista.estadoVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
            vista.textoVacio.setText(textoDeEstadoVacio());
            if (vacio) vista.progressBar.setVisibility(View.GONE);
        });
    }

    @StringRes
    private int textoDeEstadoVacio() {
        if (!modelo.consulta().isEmpty()) return R.string.vacio_busqueda;
        if (modelo.filtroStock() == FiltroStock.BAJO) return R.string.vacio_stock_bajo;
        if (modelo.filtroStock() == FiltroStock.AGOTADO) return R.string.vacio_agotados;
        return mensajeVacio();
    }

    private void pintarResumen(ResumenInventario resumen) {
        if (!mostrarResumen()) return;

        vista.tvResumen.setText(getString(R.string.formato_resumen,
                getResources().getQuantityString(R.plurals.conteo_productos,
                        resumen.totalProductos(), resumen.totalProductos()),
                getResources().getQuantityString(R.plurals.conteo_unidades,
                        resumen.unidadesTotales(), resumen.unidadesTotales()),
                Ui.moneda(resumen.valorTotal())));

        vista.chipStockBajo.setText(getString(R.string.filtro_stock_bajo, resumen.conStockBajo()));
        vista.chipAgotados.setText(getString(R.string.filtro_agotados, resumen.agotados()));

        avisarDeExistencias(resumen);
    }

    /**
     * Saca a la vista lo que ya se sabia pero habia que ir a buscar.
     *
     * Los chips de stock bajo y agotados llevan la cifra desde hace tiempo, pero hay
     * que fijarse en ellos; el aviso lo pone delante al entrar, con un atajo directo
     * a la lista de afectados.
     */
    private void avisarDeExistencias(ResumenInventario resumen) {
        if (avisoDeExistenciasDado) return;
        // Con el inventario aun vacio no hay nada que avisar: o esta cargando o
        // el filtro deja la lista sin nada.
        if (resumen.totalProductos() == 0) return;

        avisoDeExistenciasDado = true;

        String texto;
        FiltroStock destino;

        // Lo agotado manda: es lo que ya no se puede vender.
        if (resumen.agotados() > 0) {
            texto = getResources().getQuantityString(
                    R.plurals.aviso_inicio_agotados, resumen.agotados(), resumen.agotados());
            destino = FiltroStock.AGOTADO;
        } else if (resumen.conStockBajo() > 0) {
            texto = getResources().getQuantityString(R.plurals.aviso_inicio_stock_bajo,
                    resumen.conStockBajo(), resumen.conStockBajo());
            destino = FiltroStock.BAJO;
        } else {
            return;
        }

        Snackbar.make(vista.getRoot(), texto, Snackbar.LENGTH_LONG)
                .setAction(R.string.accion_ver, v -> marcarFiltro(destino))
                .show();
    }

    /** Mueve el chip correspondiente; el listener del grupo aplica el filtro. */
    private void marcarFiltro(FiltroStock filtro) {
        if (filtro == FiltroStock.AGOTADO) {
            vista.chipAgotados.setChecked(true);
        } else if (filtro == FiltroStock.BAJO) {
            vista.chipStockBajo.setChecked(true);
        } else {
            vista.chipTodos.setChecked(true);
        }
        vista.listaProductos.scrollToPosition(0);
    }

    // ------------------------------------------------------------------ escaner

    protected void lanzarEscaner() {
        ScanOptions opciones = new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                .setPrompt(getString(R.string.prompt_escaneo))
                .setBeepEnabled(true)
                .setOrientationLocked(false)
                .setBarcodeImageEnabled(false);
        escaner.launch(opciones);
    }

    private void alEscanear(ScanIntentResult resultado) {
        String codigo = resultado != null ? resultado.getContents() : null;
        if (codigo == null || codigo.trim().isEmpty()) return;
        alLeerCodigo(codigo.trim());
    }

    /** Que hacer con un codigo leido. Cada pantalla decide. */
    protected abstract void alLeerCodigo(@NonNull String codigo);

    /** Escribe el codigo en el buscador para filtrar la lista visible. */
    protected void filtrarPorCodigo(String codigo) {
        vista.buscarProductos.setQuery(codigo, false);
        vista.buscarProductos.clearFocus();
    }

    // --------------------------------------------------------------------- menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        ocultarSiProcede(menu, R.id.action_papelera, mostrarOpcionPapelera());
        ocultarSiProcede(menu, R.id.action_exportar, permitirExportar());
        // Reponer y etiquetar son tareas de quien administra el inventario, y en la
        // papelera no tienen sentido.
        // Cambiar de inventario lo puede hacer cualquiera: no modifica nada, solo
        // decide que catalogo se esta mirando.
        ocultarSiProcede(menu, R.id.action_inventarios, !esPapelera());
        ocultarSiProcede(menu, R.id.action_conteo, permitirExportar());
        ocultarSiProcede(menu, R.id.action_faltantes, permitirExportar());
        ocultarSiProcede(menu, R.id.action_etiquetas, permitirExportar());
        ocultarSiProcede(menu, R.id.action_ajustes, mostrarAjustes());

        MenuItem vistaItem = menu.findItem(R.id.action_vista);
        if (vistaItem != null) {
            boolean cuadricula = preferencias.vistaCuadricula();
            vistaItem.setTitle(cuadricula ? R.string.menu_vista_lista : R.string.menu_vista_cuadricula);
            vistaItem.setIcon(cuadricula ? R.drawable.ic_vista_lista : R.drawable.ic_vista_cuadricula);
        }

        MenuItem orden = menu.findItem(idDeMenu(modelo.orden()));
        if (orden != null) orden.setChecked(true);

        return super.onPrepareOptionsMenu(menu);
    }

    private static void ocultarSiProcede(Menu menu, int id, boolean visible) {
        MenuItem item = menu.findItem(id);
        if (item != null) item.setVisible(visible);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        OrdenProducto orden = ordenDeMenu(id);
        if (orden != null) {
            item.setChecked(true);
            modelo.cambiarOrden(orden);
            vista.listaProductos.scrollToPosition(0);
            return true;
        }

        if (id == R.id.action_vista) {
            alternarDisposicion();
            return true;
        }
        if (id == R.id.action_exportar) {
            exportarInventario();
            return true;
        }
        if (id == R.id.action_inventarios) {
            selectorInventario.launch(new Intent(this, InventariosActivity.class));
            return true;
        }
        if (id == R.id.action_conteo) {
            startActivity(new Intent(this, ConteoActivity.class));
            return true;
        }
        if (id == R.id.action_faltantes) {
            mostrarFaltantes();
            return true;
        }
        if (id == R.id.action_etiquetas) {
            generarEtiquetas();
            return true;
        }
        if (id == R.id.action_papelera) {
            startActivity(new Intent(this, PapeleraActivity.class));
            return true;
        }
        if (id == R.id.action_ajustes) {
            startActivity(AjustesActivity.intent(this));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @SuppressWarnings("NotifyDataSetChanged") // Cambia el tipo de vista de todas las filas.
    private void alternarDisposicion() {
        boolean cuadricula = !preferencias.vistaCuadricula();
        preferencias.guardarVistaCuadricula(cuadricula);
        aplicarDisposicion(cuadricula);
        // El adaptador cambia de formato de fila: hay que rehacer las vistas.
        adaptador.notifyDataSetChanged();
        invalidateOptionsMenu();
    }

    /**
     * Ofrece la lista de lo que hay que reponer y la deja lista para mandar.
     *
     * Todo viene marcado: lo normal es querer la lista entera, y desmarcar lo que
     * sobra es menos trabajo que ir marcando uno a uno.
     */
    private void mostrarFaltantes() {
        List<Producto> candidatos = ListaFaltantes.candidatos(
                modelo.todos(), preferencias.umbralStockBajo());

        if (candidatos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_sin_faltantes));
            return;
        }

        CharSequence[] etiquetas = new CharSequence[candidatos.size()];
        boolean[] marcados = new boolean[candidatos.size()];
        for (int i = 0; i < candidatos.size(); i++) {
            etiquetas[i] = ListaFaltantes.resumen(candidatos.get(i),
                    getString(R.string.faltantes_agotado),
                    getString(R.string.faltantes_quedan));
            marcados[i] = true;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.titulo_faltantes)
                .setMultiChoiceItems(etiquetas, marcados,
                        (dialogo, indice, marcado) -> marcados[indice] = marcado)
                .setPositiveButton(R.string.accion_compartir_lista,
                        (d, w) -> compartirFaltantes(candidatos, marcados))
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    private void compartirFaltantes(List<Producto> candidatos, boolean[] marcados) {
        List<Producto> elegidos = new ArrayList<>();
        for (int i = 0; i < candidatos.size(); i++) {
            if (marcados[i]) elegidos.add(candidatos.get(i));
        }

        if (elegidos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_nada_seleccionado));
            return;
        }

        String fecha = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date());
        String texto = ListaFaltantes.componer(elegidos, new ListaFaltantes.Plantilla(
                getString(R.string.faltantes_encabezado, fecha),
                getString(R.string.faltantes_linea_agotado),
                getString(R.string.faltantes_linea_bajo),
                getString(R.string.faltantes_pie)));

        // Texto plano: el destino habitual es un chat, no un archivo adjunto.
        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType("text/plain");
        envio.putExtra(Intent.EXTRA_TEXT, texto);
        envio.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.faltantes_asunto));
        startActivity(Intent.createChooser(envio, getString(R.string.accion_compartir_lista)));
    }

    /**
     * Genera etiquetas de los productos que se estan viendo.
     *
     * Se usa la lista filtrada y no el inventario entero: asi se puede buscar
     * "cable", ver los cuatro que salen e imprimir solo esos.
     */
    private void generarEtiquetas() {
        generarEtiquetasDe(modelo.visibles());
    }

    private void generarEtiquetasDe(List<Producto> productos) {
        if (productos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_nada_que_exportar));
            return;
        }

        conPermisoDeDescarga(() -> EtiquetasPdf.generarAsync(this, productos,
                (archivo, etiquetas, error) -> {
                    if (archivo == null) {
                        Ui.aviso(vista.getRoot(), getString(error == null
                                ? R.string.msg_etiquetas_sin_codigo
                                : R.string.msg_etiquetas_error));
                        return;
                    }
                    avisarDeDescarga(archivo, getResources().getQuantityString(
                            R.plurals.msg_etiquetas_listas, etiquetas, etiquetas));
                }));
    }

    private void exportarInventario() {
        exportarProductos(modelo.todos());
    }

    private void exportarProductos(List<Producto> productos) {
        if (productos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_nada_que_exportar));
            return;
        }

        conPermisoDeDescarga(() -> ExportadorExcel.exportarAsync(this, productos,
                (archivo, error) -> {
                    if (archivo == null) {
                        Ui.aviso(vista.getRoot(), getString(R.string.msg_export_error));
                        return;
                    }
                    avisarDeDescarga(archivo, getString(R.string.msg_export_listo));
                }));
    }

    /**
     * Confirma que el archivo quedo guardado y ofrece abrirlo.
     *
     * El archivo va a la carpeta Descargas y no a un dialogo de compartir: primero
     * se guarda, y ya se decide despues que hacer con el.
     */
    private void avisarDeDescarga(Descargas.Guardado archivo, String encabezado) {
        String texto = encabezado + " - " + getString(R.string.msg_guardado_en_descargas);
        Snackbar aviso = Snackbar.make(vista.getRoot(), texto, Snackbar.LENGTH_LONG);

        Intent abrir = intentParaAbrir(archivo);
        if (abrir != null) {
            aviso.setAction(R.string.accion_abrir, v -> startActivity(abrir));
        }
        aviso.show();
    }

    /**
     * @return null si no hay forma de abrirlo: en Android 9 y anteriores el archivo
     * se escribe directamente en disco y no queda un content:// que ofrecer.
     */
    @Nullable
    private Intent intentParaAbrir(Descargas.Guardado archivo) {
        if (archivo.uri() == null) return null;

        Intent abrir = new Intent(Intent.ACTION_VIEW);
        abrir.setDataAndType(archivo.uri(), getContentResolver().getType(archivo.uri()));
        abrir.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        // Sin una app capaz de abrirlo, ofrecer el boton solo llevaria a un error.
        return abrir.resolveActivity(getPackageManager()) != null ? abrir : null;
    }

    /**
     * Ejecuta la descarga, pidiendo permiso antes si la version de Android lo exige.
     *
     * Desde Android 10 se escribe via MediaStore y no hace falta ningun permiso;
     * por debajo, escribir en Descargas es tocar el almacenamiento compartido y el
     * sistema lo protege.
     */
    private void conPermisoDeDescarga(Runnable descarga) {
        boolean concedido = ContextCompat.checkSelfPermission(this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        if (!Descargas.necesitaPermiso() || concedido) {
            descarga.run();
            return;
        }

        descargaPendiente = descarga;
        permisoAlmacenamiento.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
    }

    private static OrdenProducto ordenDeMenu(int id) {
        if (id == R.id.filter_recientes) return OrdenProducto.RECIENTES;
        if (id == R.id.filter_antiguos) return OrdenProducto.ANTIGUOS;
        if (id == R.id.filter_precio_asc) return OrdenProducto.PRECIO_ASC;
        if (id == R.id.filter_precio_desc) return OrdenProducto.PRECIO_DESC;
        if (id == R.id.filter_az) return OrdenProducto.NOMBRE_AZ;
        if (id == R.id.filter_stock_asc) return OrdenProducto.STOCK_ASC;
        if (id == R.id.filter_valor_desc) return OrdenProducto.VALOR_DESC;
        return null;
    }

    private static int idDeMenu(OrdenProducto orden) {
        switch (orden) {
            case ANTIGUOS:
                return R.id.filter_antiguos;
            case PRECIO_ASC:
                return R.id.filter_precio_asc;
            case PRECIO_DESC:
                return R.id.filter_precio_desc;
            case NOMBRE_AZ:
                return R.id.filter_az;
            case STOCK_ASC:
                return R.id.filter_stock_asc;
            case VALOR_DESC:
                return R.id.filter_valor_desc;
            case RECIENTES:
            default:
                return R.id.filter_recientes;
        }
    }

    // ----------------------------------------------------------------- acciones

    protected void volverAlLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Abre la ficha del producto, salvo que haya una seleccion en marcha: entonces
     * el toque marca y desmarca, que es lo que se espera de este modo.
     */
    @Override
    public void alTocar(Producto producto) {
        if (modelo.haySeleccion()) {
            modelo.alternarSeleccion(producto);
            return;
        }
        if (producto.getId() == null) return;

        Intent intent = new Intent(this, DetalleProductoActivity.class);
        intent.putExtra(DetalleProductoActivity.EXTRA_ID, producto.getId());
        startActivity(intent);
    }

    @Override
    public void alMantenerPulsado(Producto producto) {
        modelo.alternarSeleccion(producto);
    }

    // ------------------------------------------------------- seleccion multiple

    /**
     * Abre, actualiza o cierra la barra contextual segun lo que haya marcado.
     *
     * Se reacciona al estado del ViewModel en lugar de manejar la barra desde cada
     * toque: asi la seleccion sobrevive a una rotacion, que destruye el ActionMode.
     */
    private void alCambiarLaSeleccion(Set<Integer> marcados) {
        adaptador.setSeleccion(marcados);

        if (marcados.isEmpty()) {
            if (modoSeleccion != null) {
                ActionMode cerrando = modoSeleccion;
                modoSeleccion = null;
                cerrando.finish();
            }
            return;
        }

        if (modoSeleccion == null) {
            modoSeleccion = startSupportActionMode(new SeleccionCallback());
        }
        if (modoSeleccion != null) {
            modoSeleccion.setTitle(getString(R.string.sel_titulo, marcados.size()));
            // Saber cuantas unidades y cuanto dinero se lleva marcado evita tener
            // que sumarlo aparte antes de exportarlo o borrarlo.
            ResumenInventario resumen = modelo.resumenSeleccion();
            modoSeleccion.setSubtitle(getString(R.string.sel_resumen,
                    getResources().getQuantityString(R.plurals.conteo_unidades,
                            resumen.unidadesTotales(), resumen.unidadesTotales()),
                    Ui.moneda(resumen.valorTotal())));
            modoSeleccion.invalidate();
        }
    }

    /** Acciones disponibles sobre lo seleccionado. */
    private final class SeleccionCallback implements ActionMode.Callback {

        @Override
        public boolean onCreateActionMode(ActionMode modo, Menu menu) {
            modo.getMenuInflater().inflate(R.menu.menu_seleccion, menu);
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode modo, Menu menu) {
            boolean papelera = esPapelera();
            boolean admin = modoAdaptador() != ProductoAdapter.Modo.LECTURA;

            // En la papelera se restaura o se borra del todo; fuera de ella, se
            // manda a la papelera. Exportar solo tiene sentido con inventario vivo.
            ocultarSiProcede(menu, R.id.sel_eliminar, admin && !papelera);
            ocultarSiProcede(menu, R.id.sel_restaurar, papelera);
            ocultarSiProcede(menu, R.id.sel_borrar, papelera);
            ocultarSiProcede(menu, R.id.sel_etiquetas, permitirExportar());
            ocultarSiProcede(menu, R.id.sel_excel, permitirExportar());
            return true;
        }

        @Override
        public boolean onActionItemClicked(ActionMode modo, MenuItem item) {
            return ejecutarAccionDeSeleccion(item.getItemId());
        }

        @Override
        public void onDestroyActionMode(ActionMode modo) {
            modoSeleccion = null;
            // Cerrar la barra con el boton de atras tambien limpia lo marcado.
            modelo.limpiarSeleccion();
        }
    }

    private boolean ejecutarAccionDeSeleccion(int id) {
        List<Producto> elegidos = modelo.productosSeleccionados();
        if (elegidos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.sel_nada_seleccionado));
            return true;
        }

        if (id == R.id.sel_todos) {
            modelo.seleccionarVisibles();
            return true;
        }
        if (id == R.id.sel_compartir) {
            compartirSeleccion(elegidos);
            return true;
        }
        if (id == R.id.sel_etiquetas) {
            generarEtiquetasDe(elegidos);
            return true;
        }
        if (id == R.id.sel_excel) {
            exportarProductos(elegidos);
            return true;
        }
        if (id == R.id.sel_eliminar) {
            confirmarLote(R.plurals.sel_confirmar_papelera, elegidos.size(),
                    () -> modelo.moverSeleccionAPapelera());
            return true;
        }
        if (id == R.id.sel_restaurar) {
            modelo.restaurarSeleccion();
            return true;
        }
        if (id == R.id.sel_borrar) {
            confirmarLote(R.plurals.sel_confirmar_borrado, elegidos.size(),
                    () -> modelo.eliminarSeleccionDefinitivamente());
            return true;
        }
        return false;
    }

    private void confirmarLote(int plural, int cantidad, Runnable accion) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogo_confirmar)
                .setMessage(getResources().getQuantityString(plural, cantidad, cantidad))
                .setPositiveButton(R.string.dialogo_si, (d, w) -> accion.run())
                .setNegativeButton(R.string.dialogo_no, null)
                .show();
    }

    /** Manda los productos elegidos como texto plano, sin adjuntar nada. */
    private void compartirSeleccion(List<Producto> elegidos) {
        String fecha = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date());
        String texto = ResumenProductos.componer(elegidos, new ResumenProductos.Plantilla(
                getString(R.string.sel_encabezado, fecha),
                getString(R.string.sel_linea),
                getString(R.string.sel_pie)));

        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType("text/plain");
        envio.putExtra(Intent.EXTRA_TEXT, texto);
        envio.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.sel_asunto));
        startActivity(Intent.createChooser(envio, getString(R.string.accion_compartir)));

        modelo.limpiarSeleccion();
    }

    // Implementaciones por defecto de ProductoAdapter.Acciones: en modo LECTURA
    // estos botones ni siquiera se muestran.

    @Override
    public void alEditar(Producto producto) {
        // Sin accion.
    }

    @Override
    public void alRestaurar(Producto producto) {
        // Sin accion.
    }

    @Override
    public void alEliminar(Producto producto) {
        // Sin accion.
    }

    /** Dialogo de confirmacion reutilizado por las subclases. */
    protected void confirmar(@StringRes int titulo, @StringRes int mensaje,
                             @StringRes int textoAceptar, Runnable accion) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton(textoAceptar, (d, w) -> accion.run())
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }
}
