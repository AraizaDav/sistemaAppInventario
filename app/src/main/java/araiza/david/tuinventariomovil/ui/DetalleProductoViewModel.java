package araiza.david.tuinventariomovil.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.model.MovimientoStock;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.util.Evento;
import araiza.david.tuinventariomovil.util.Sondeo;
import araiza.david.tuinventariomovil.util.Ui;

/** Estado de la ficha de producto, incluido el ajuste rapido de existencias. */
public class DetalleProductoViewModel extends AndroidViewModel {

    /**
     * Ritmo del sondeo de este producto. Se consulta un solo registro, mucho mas
     * barato que el listado completo, pero igualmente se espacia mientras no cambie
     * nada y vuelve al minimo en cuanto se detecta movimiento.
     */
    private static final long SINCRONIZACION_MINIMA_MS = 8_000L;
    private static final long SINCRONIZACION_MAXIMA_MS = 40_000L;

    private final ProductoRepository repositorio = ProductoRepository.obtener();

    private final Sondeo sondeo = new Sondeo(
            SINCRONIZACION_MINIMA_MS, SINCRONIZACION_MAXIMA_MS, this::sincronizar);

    private final MutableLiveData<Producto> producto = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> cerrar = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> cambioRemoto = new MutableLiveData<>();
    private final MutableLiveData<List<MovimientoStock>> movimientos =
            new MutableLiveData<>(Collections.emptyList());

    @Nullable
    private Integer idProducto;

    public DetalleProductoViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Producto> producto() {
        return producto;
    }

    public LiveData<Boolean> ocupado() {
        return ocupado;
    }

    public LiveData<Evento<String>> mensaje() {
        return mensaje;
    }

    public LiveData<Evento<Boolean>> cerrar() {
        return cerrar;
    }

    /** Ultimos cambios de existencias de este producto. */
    public LiveData<List<MovimientoStock>> movimientos() {
        return movimientos;
    }

    /** Aviso de que otra persona acaba de tocar justo este producto. */
    public LiveData<Evento<String>> cambioRemoto() {
        return cambioRemoto;
    }

    /** Cuantas lineas de historial se piden: caben en pantalla sin paginar. */
    private static final int MOVIMIENTOS_VISIBLES = 15;

    public void cargar(int id) {
        if (idProducto != null) return;
        idProducto = id;
        descargar(true);
        cargarMovimientos();
    }

    /**
     * Trae el historial. Va aparte de la ficha para que un fallo aqui no impida ver
     * el producto: el historial es informacion util, pero secundaria.
     */
    private void cargarMovimientos() {
        if (idProducto == null) return;

        repositorio.obtenerMovimientos(idProducto, MOVIMIENTOS_VISIBLES,
                new RespuestaCallback<List<MovimientoStock>>() {
                    @Override
                    public void alCompletar(List<MovimientoStock> lista) {
                        movimientos.setValue(lista);
                    }

                    @Override
                    public void alFallar(String error) {
                        // Sin conexion el historial simplemente no aparece; avisar de
                        // ello taparia el mensaje de lo que si importa.
                        movimientos.setValue(Collections.emptyList());
                    }
                });
    }

    /** Vuelve a pedir los datos; se usa al regresar de la pantalla de edicion. */
    public void recargar() {
        if (idProducto == null || producto.getValue() == null) return;
        descargar(false);
        cargarMovimientos();
    }

    private void descargar(boolean cerrarSiFalla) {
        ocupado.setValue(true);
        repositorio.obtenerPorId(idProducto, new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto dato) {
                ocupado.setValue(false);
                producto.setValue(dato);
            }

            @Override
            public void alFallar(String error) {
                ocupado.setValue(false);
                mensaje.setValue(new Evento<>(error));
                if (cerrarSiFalla) cerrar.setValue(new Evento<>(true));
            }
        });
    }

    // ----------------------------------------------------------- sincronizacion

    /**
     * Vigila este producto concreto. Se llama al entrar en primer plano: no tiene
     * sentido consultar el servidor con la pantalla oculta.
     */
    public void iniciarSincronizacion() {
        if (idProducto == null) return;
        sondeo.iniciar();
    }

    public void detenerSincronizacion() {
        sondeo.detener();
    }

    /**
     * Comprueba en silencio si el producto cambio y, si cambio, refresca la ficha y
     * explica que fue lo que cambio.
     */
    private void sincronizar() {
        if (idProducto == null) return;
        // Si hay una escritura propia en marcha, la respuesta de esa peticion es la
        // que manda: sondear ahora solo daria un aviso duplicado.
        if (Boolean.TRUE.equals(ocupado.getValue())) {
            reprogramar(false);
            return;
        }

        Producto anterior = producto.getValue();
        repositorio.obtenerPorId(idProducto, new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto dato) {
                boolean cambio = anterior != null && !anterior.equals(dato);
                if (cambio) {
                    producto.setValue(dato);
                    cambioRemoto.setValue(new Evento<>(describirCambio(anterior, dato)));
                    // El cambio de otra persona ya dejo su linea en el historial.
                    if (anterior.getStock() != dato.getStock()) cargarMovimientos();
                }
                reprogramar(cambio);
            }

            @Override
            public void alFallar(String error) {
                // Silencio: es una comprobacion de fondo. Si el producto desaparecio
                // del servidor, el usuario lo vera al intentar operar con el.
                reprogramar(false);
            }
        });
    }

    private void reprogramar(boolean huboCambio) {
        sondeo.programarSiguiente(huboCambio);
    }

    /** Un aviso concreto es mas util que un generico "algo cambio". */
    private String describirCambio(Producto antes, Producto ahora) {
        if (ahora.isEnPapelera() && !antes.isEnPapelera()) {
            return getApplication().getString(R.string.sync_detalle_a_papelera);
        }

        boolean cambioStock = antes.getStock() != ahora.getStock();
        boolean cambioPrecio = antes.getPrecio() != ahora.getPrecio();

        if (cambioStock && !cambioPrecio) {
            return getApplication().getString(R.string.sync_detalle_stock,
                    antes.getStock(), ahora.getStock());
        }
        if (cambioPrecio && !cambioStock) {
            return getApplication().getString(R.string.sync_detalle_precio,
                    Ui.moneda(ahora.getPrecio()));
        }
        return getApplication().getString(R.string.sync_detalle_generico);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        detenerSincronizacion();
    }

}
