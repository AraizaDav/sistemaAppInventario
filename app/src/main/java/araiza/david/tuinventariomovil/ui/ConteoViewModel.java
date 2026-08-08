package araiza.david.tuinventariomovil.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.local.ConteoEntity;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Conteo;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ProductoRequest;
import araiza.david.tuinventariomovil.util.Evento;

/**
 * Estado de un recuento fisico.
 *
 * El conteo vive aqui y no en la Activity porque una sesion de inventario dura un
 * buen rato: rotar el movil o que el sistema recree la pantalla no puede tirar por
 * la borda media hora de escaneos.
 */
public class ConteoViewModel extends AndroidViewModel {

    private final ProductoRepository repositorio = ProductoRepository.obtener();
    private final Conteo conteo = new Conteo();

    private final MutableLiveData<List<Conteo.Linea>> lineas =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    private final MutableLiveData<Evento<Producto>> escaneado = new MutableLiveData<>();
    private final MutableLiveData<Boolean> aplicando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Integer>> aplicado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> reanudado = new MutableLiveData<>();

    /** Evita volver a leer el recuento guardado tras una rotacion. */
    private boolean restauracionHecha;

    public ConteoViewModel(@NonNull Application application) {
        super(application);
    }

    /** Numero de productos recuperados de un recuento anterior. */
    public LiveData<Evento<Integer>> reanudado() {
        return reanudado;
    }

    /**
     * Recupera un recuento que se quedo a medias.
     *
     * Antes el conteo vivia solo en memoria: bastaba con que el sistema cerrara la
     * app para perder todo lo escaneado. Ahora se guarda en cada cambio y se
     * recupera al volver.
     */
    public void reanudarSiHayGuardado() {
        if (restauracionHecha) return;
        restauracionHecha = true;

        repositorio.cargarConteo(guardadas -> {
            if (guardadas.isEmpty()) return;

            List<Conteo.Linea> lineasGuardadas = new ArrayList<>(guardadas.size());
            for (ProductoRepository.LineaGuardada guardada : guardadas) {
                lineasGuardadas.add(new Conteo.Linea(guardada.producto(), guardada.contado()));
            }

            conteo.restaurar(lineasGuardadas);
            publicar();
            reanudado.setValue(new Evento<>(lineasGuardadas.size()));
        });
    }

    public LiveData<List<Conteo.Linea>> lineas() {
        return lineas;
    }

    public LiveData<Evento<String>> mensaje() {
        return mensaje;
    }

    /** Producto recien contado, para confirmar el escaneo sin mirar la lista. */
    public LiveData<Evento<Producto>> escaneado() {
        return escaneado;
    }

    public LiveData<Boolean> aplicando() {
        return aplicando;
    }

    /** Numero de productos corregidos al terminar. */
    public LiveData<Evento<Integer>> aplicado() {
        return aplicado;
    }

    public int productosContados() {
        return conteo.productos();
    }

    public int unidadesContadas() {
        return conteo.unidades();
    }

    public int descuadres() {
        return conteo.descuadres().size();
    }

    public boolean vacio() {
        return conteo.vacio();
    }

    // ----------------------------------------------------------------- escaneo

    /**
     * Suma una unidad al producto del codigo leido.
     *
     * Se busca en la copia local: durante un recuento se escanea sin parar y con el
     * movil dentro de un almacen, donde la cobertura es lo primero que falta.
     */
    public void escanear(@Nullable String codigo) {
        repositorio.buscarPorCodigoLocal(codigo, encontrado -> {
            if (encontrado == null) {
                mensaje.setValue(new Evento<>(
                        getApplication().getString(R.string.msg_escaneo_no_encontrado)));
                return;
            }
            conteo.sumar(encontrado, 1);
            publicar();
            escaneado.setValue(new Evento<>(encontrado));
        });
    }

    /** Corrige a mano lo contado de un producto ya en la lista. */
    public void ajustar(Conteo.Linea linea, int delta) {
        conteo.sumar(linea.producto(), delta);
        publicar();
    }

    public void fijar(Conteo.Linea linea, int cantidad) {
        conteo.fijar(linea.producto(), cantidad);
        publicar();
    }

    public void quitar(Conteo.Linea linea) {
        conteo.quitar(linea.producto().getId());
        publicar();
    }

    // --------------------------------------------------------------- aplicacion

    /**
     * Escribe en el servidor solo los productos que no cuadran.
     *
     * Se guardan uno a uno y en cadena, no en paralelo: son varias escrituras
     * seguidas y lanzarlas todas a la vez castiga al servidor sin ganar tiempo real.
     */
    public void aplicar() {
        if (Boolean.TRUE.equals(aplicando.getValue())) return;

        List<Conteo.Linea> pendientes = conteo.descuadres();
        if (pendientes.isEmpty()) {
            aplicado.setValue(new Evento<>(0));
            return;
        }

        aplicando.setValue(true);
        guardarDesde(pendientes, 0, 0);
    }

    private void guardarDesde(List<Conteo.Linea> pendientes, int indice, int corregidos) {
        if (indice >= pendientes.size()) {
            aplicando.setValue(false);
            conteo.vaciar();
            publicar();
            aplicado.setValue(new Evento<>(corregidos));
            return;
        }

        Conteo.Linea linea = pendientes.get(indice);
        Producto producto = linea.producto();

        // Sin version de fila a proposito: en un recuento fisico la cifra que manda
        // es la que se acaba de contar en el estante, no la que hubiera guardada.
        // El historial deja constancia de que el cambio vino de un conteo.
        ProductoRequest peticion = ProductoRequest.sinTocarImagen(
                producto.getNombre(), producto.getPrecio(), linea.contado(),
                producto.getDescripcion(), producto.getCodigo(), null,
                new SessionManager(getApplication()).usuario(),
                getApplication().getString(R.string.ajuste_nota_conteo));

        repositorio.actualizar(producto.getId(), peticion, new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto guardado) {
                guardarDesde(pendientes, indice + 1, corregidos + 1);
            }

            @Override
            public void alFallar(String error) {
                // Un fallo no aborta el resto: lo ya corregido queda hecho y se
                // avisa de lo que no se pudo guardar.
                mensaje.setValue(new Evento<>(getApplication().getString(
                        R.string.msg_conteo_error_producto, producto.getNombre(), error)));
                guardarDesde(pendientes, indice + 1, corregidos);
            }
        });
    }

    private void publicar() {
        lineas.setValue(conteo.enOrdenDeEscaneo());
        guardarConteo();
    }

    /**
     * Vuelca el recuento a la base local.
     *
     * Se hace en cada cambio y no al salir: el sistema puede matar la app sin
     * avisar, y entonces no hay ningun "al salir" en el que guardar.
     */
    private void guardarConteo() {
        List<Conteo.Linea> actuales = conteo.enOrdenDeGuardado();
        List<ConteoEntity> filas = new ArrayList<>(actuales.size());

        for (int i = 0; i < actuales.size(); i++) {
            Conteo.Linea linea = actuales.get(i);
            Integer id = linea.producto().getId();
            if (id != null) filas.add(new ConteoEntity(id, linea.contado(), i));
        }
        repositorio.guardarConteo(filas);
    }
}
