package araiza.david.tuinventariomovil.ui;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.ProductoRequest;
import araiza.david.tuinventariomovil.data.model.UnidadMedida;
import araiza.david.tuinventariomovil.util.Evento;
import araiza.david.tuinventariomovil.util.FuenteImagen;
import araiza.david.tuinventariomovil.util.ImagenUtil;

/**
 * Estado del formulario de producto (creacion y edicion).
 *
 * La imagen procesada vive aqui: antes se guardaba en un campo de la Activity y
 * una rotacion durante la compresion la perdia sin aviso.
 *
 * Guardar solo manda la foto si de verdad se cambio. Antes se reenviaba entera en
 * cada edicion, asi que corregir una errata en el nombre subia otra vez cien kB de
 * Base64 -y si la peticion no la llevaba, el servidor la borraba.
 */
public class ProductoFormViewModel extends AndroidViewModel {

    private final ProductoRepository repositorio = ProductoRepository.obtener();

    private final MutableLiveData<Producto> producto = new MutableLiveData<>();
    private final MutableLiveData<Boolean> guardando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> procesandoImagen = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> terminado = new MutableLiveData<>();
    private final MutableLiveData<FuenteImagen> vistaPrevia =
            new MutableLiveData<>(FuenteImagen.ninguna());

    /** Producto que ya usa el codigo escrito; null si el codigo esta libre. */
    private final MutableLiveData<Producto> codigoOcupado = new MutableLiveData<>();

    /** Base64 de la foto elegida en esta sesion; null si no se ha tocado. */
    @Nullable
    private String imagenNueva;

    private boolean imagenBorrada;
    private boolean productoCargado;

    /** Unidad elegida en la pantalla; piezas mientras no se toque. */
    private UnidadMedida unidad = UnidadMedida.POR_DEFECTO;

    public ProductoFormViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Producto> producto() {
        return producto;
    }

    public LiveData<Boolean> guardando() {
        return guardando;
    }

    public LiveData<Boolean> procesandoImagen() {
        return procesandoImagen;
    }

    public LiveData<Evento<String>> mensaje() {
        return mensaje;
    }

    /** Se emite cuando la pantalla ya puede cerrarse. */
    public LiveData<Evento<Boolean>> terminado() {
        return terminado;
    }

    /** Que foto debe pintarse en la vista previa. */
    public LiveData<FuenteImagen> vistaPrevia() {
        return vistaPrevia;
    }

    /**
     * Producto que ya tiene el codigo que se esta escribiendo, o null si esta libre.
     */
    public LiveData<Producto> codigoOcupado() {
        return codigoOcupado;
    }

    /**
     * Avisa antes de guardar si el codigo ya esta en uso.
     *
     * El servidor tambien lo rechaza, pero lo hace despues de que el usuario haya
     * rellenado toda la ficha. Comprobarlo contra la copia local en cuanto se
     * escanea evita ese viaje en balde y, sobre todo, evita crear un producto
     * repetido creyendo que no existia.
     */
    public void comprobarCodigo(@Nullable String codigo) {
        String limpio = codigo != null ? codigo.trim() : "";
        if (limpio.isEmpty()) {
            codigoOcupado.setValue(null);
            return;
        }

        repositorio.buscarPorCodigoLocal(limpio, encontrado -> {
            // El propio producto que se esta editando no es un duplicado de si mismo.
            Producto actual = producto.getValue();
            boolean esElMismo = encontrado != null && actual != null
                    && encontrado.getId() != null
                    && encontrado.getId().equals(actual.getId());

            codigoOcupado.setValue(esElMismo ? null : encontrado);
        });
    }

    public UnidadMedida unidad() {
        return unidad;
    }

    public void cambiarUnidad(UnidadMedida nueva) {
        unidad = nueva;
    }

    public boolean hayImagen() {
        if (imagenNueva != null) return true;
        if (imagenBorrada) return false;
        Producto actual = producto.getValue();
        return actual != null && actual.tieneImagen();
    }

    /** True si el usuario cambio o quito la foto y hay que enviarla al servidor. */
    public boolean imagenModificada() {
        return imagenNueva != null || imagenBorrada;
    }

    // ------------------------------------------------------------------- carga

    public void cargarProducto(Integer id) {
        if (productoCargado) return;
        productoCargado = true;
        guardando.setValue(true);

        repositorio.obtenerPorId(id, new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto dato) {
                guardando.setValue(false);
                unidad = dato.unidadMedida();
                producto.setValue(dato);
                refrescarVistaPrevia();
            }

            @Override
            public void alFallar(String error) {
                guardando.setValue(false);
                productoCargado = false;
                mensaje.setValue(new Evento<>(error));
                terminado.setValue(new Evento<>(false));
            }
        });
    }

    // ------------------------------------------------------------------ imagen

    public void procesarImagen(Uri uri) {
        procesandoImagen.setValue(true);
        ImagenUtil.comprimirAsync(getApplication(), uri, base64 -> {
            procesandoImagen.setValue(false);
            if (base64 == null) {
                mensaje.setValue(new Evento<>(
                        getApplication().getString(R.string.msg_imagen_error)));
                return;
            }
            imagenNueva = base64;
            imagenBorrada = false;
            refrescarVistaPrevia();
        });
    }

    public void quitarImagen() {
        imagenNueva = null;
        imagenBorrada = true;
        refrescarVistaPrevia();
    }

    private void refrescarVistaPrevia() {
        if (imagenNueva != null) {
            vistaPrevia.setValue(FuenteImagen.local(imagenNueva));
        } else if (imagenBorrada) {
            vistaPrevia.setValue(FuenteImagen.ninguna());
        } else {
            vistaPrevia.setValue(FuenteImagen.guardada(producto.getValue()));
        }
    }

    // ---------------------------------------------------------------- guardado

    public void crear(String nombre, double precio, int stock, String descripcion,
                      String codigo) {
        if (Boolean.TRUE.equals(guardando.getValue())) return;
        guardando.setValue(true);

        String autor = autor();
        // El alta indica en que inventario entra; el resto de operaciones no lo
        // necesitan porque el producto ya pertenece a uno.
        int inventario = Preferencias.obtener().inventarioActivo();

        ProductoRequest peticion = imagenNueva != null
                ? ProductoRequest.conImagen(nombre, precio, stock, descripcion, codigo,
                unidad.codigo(), imagenNueva, null, autor, inventario)
                : ProductoRequest.altaEnInventario(nombre, precio, stock, descripcion,
                codigo, unidad.codigo(), autor, inventario);

        repositorio.crear(peticion, respuestaGuardado(R.string.msg_producto_creado));
    }

    public void actualizar(Integer id, String nombre, double precio, int stock,
                           String descripcion, String codigo) {
        if (Boolean.TRUE.equals(guardando.getValue())) return;
        guardando.setValue(true);

        // La version que tenia el producto al abrirlo. Si otra persona lo edito
        // mientras tanto, el servidor responde con un conflicto en lugar de dejar
        // que este guardado pise el suyo sin que nadie se entere.
        Producto actual = producto.getValue();
        String rowVersion = actual != null ? actual.getRowVersion() : null;

        String autor = autor();
        ProductoRequest peticion = imagenModificada()
                ? ProductoRequest.conImagen(nombre, precio, stock, descripcion, codigo,
                unidad.codigo(), imagenNueva, rowVersion, autor)
                : ProductoRequest.sinTocarImagen(nombre, precio, stock, descripcion, codigo,
                unidad.codigo(), rowVersion, autor, null);

        repositorio.actualizar(id, peticion,
                respuestaGuardado(R.string.msg_producto_actualizado));
    }

    public void moverAPapelera(Integer id) {
        if (Boolean.TRUE.equals(guardando.getValue())) return;
        guardando.setValue(true);

        repositorio.moverAPapelera(id, new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                guardando.setValue(false);
                terminado.setValue(new Evento<>(true));
            }

            @Override
            public void alFallar(String error) {
                guardando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    /** Quien firma el cambio en el historial de existencias. */
    private String autor() {
        return new SessionManager(getApplication()).usuario();
    }

    private RespuestaCallback<Producto> respuestaGuardado(int mensajeExito) {
        return new RespuestaCallback<Producto>() {
            @Override
            public void alCompletar(Producto dato) {
                guardando.setValue(false);
                mensaje.setValue(new Evento<>(getApplication().getString(mensajeExito)));
                terminado.setValue(new Evento<>(true));
            }

            @Override
            public void alFallar(String error) {
                guardando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        };
    }
}
