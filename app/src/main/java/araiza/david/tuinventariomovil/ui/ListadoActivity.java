package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.SearchView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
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

import java.util.List;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.CambiosInventario;
import araiza.david.tuinventariomovil.data.model.FiltroStock;
import araiza.david.tuinventariomovil.data.model.OrdenProducto;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ResumenInventario;
import araiza.david.tuinventariomovil.databinding.ActivityListadoBinding;
import araiza.david.tuinventariomovil.ui.adapter.ProductoAdapter;
import araiza.david.tuinventariomovil.util.ExportadorExcel;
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

    private final ActivityResultLauncher<ScanOptions> escaner =
            registerForActivityResult(new ScanContract(), this::alEscanear);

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

        modelo.cargarSiHaceFalta();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Vuelve a consultar al servidor solo si la copia en memoria caduco o si
        // se creo o edito un producto mientras estabamos fuera.
        modelo.cargar(false);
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

        if (mostrarFlechaAtras()) {
            vista.toolbar.setNavigationIcon(R.drawable.ic_flecha_atras);
            vista.toolbar.setNavigationContentDescription(R.string.desc_regresar);
            vista.toolbar.setNavigationOnClickListener(v -> finish());
        }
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

        modelo.cambiosRemotos().observe(this, evento -> {
            CambiosInventario cambios = evento != null ? evento.consumir() : null;
            if (cambios != null) avisarDeCambiosRemotos(cambios);
        });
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

    private void exportarInventario() {
        List<Producto> productos = modelo.todos();
        if (productos.isEmpty()) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_nada_que_exportar));
            return;
        }

        ExportadorExcel.exportarAsync(this, productos, (archivo, error) -> {
            if (archivo == null) {
                Ui.aviso(vista.getRoot(), getString(R.string.msg_export_error));
                return;
            }
            Intent envio = ExportadorExcel.intentDeCompartir(
                    archivo, getString(R.string.export_asunto));
            startActivity(Intent.createChooser(envio, getString(R.string.accion_exportar)));
        });
    }

    private static OrdenProducto ordenDeMenu(int id) {
        if (id == R.id.filter_recientes) return OrdenProducto.RECIENTES;
        if (id == R.id.filter_antiguos) return OrdenProducto.ANTIGUOS;
        if (id == R.id.filter_precio_asc) return OrdenProducto.PRECIO_ASC;
        if (id == R.id.filter_precio_desc) return OrdenProducto.PRECIO_DESC;
        if (id == R.id.filter_az) return OrdenProducto.NOMBRE_AZ;
        if (id == R.id.filter_stock_asc) return OrdenProducto.STOCK_ASC;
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

    /** Abre la ficha del producto; disponible en todos los modos. */
    @Override
    public void alTocar(Producto producto) {
        if (producto.getId() == null) return;
        Intent intent = new Intent(this, DetalleProductoActivity.class);
        intent.putExtra(DetalleProductoActivity.EXTRA_ID, producto.getId());
        startActivity(intent);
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
