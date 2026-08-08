package araiza.david.tuinventariomovil.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.util.Evento;

/** Estado de la pantalla de inventarios. */
public class InventariosViewModel extends AndroidViewModel {

    private final ProductoRepository repositorio = ProductoRepository.obtener();

    private final MutableLiveData<List<Inventario>> inventarios =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> activoCambiado = new MutableLiveData<>();

    private boolean cargaHecha;

    public InventariosViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<Inventario>> inventarios() {
        return inventarios;
    }

    public LiveData<Boolean> cargando() {
        return cargando;
    }

    public LiveData<Evento<String>> mensaje() {
        return mensaje;
    }

    /** Se emite cuando cambia el inventario activo, para cerrar y recargar. */
    public LiveData<Evento<Integer>> activoCambiado() {
        return activoCambiado;
    }

    public int activo() {
        return Preferencias.obtener().inventarioActivo();
    }

    public void cargarSiHaceFalta() {
        if (cargaHecha) return;
        cargar();
    }

    public void cargar() {
        if (Boolean.TRUE.equals(cargando.getValue())) return;

        cargaHecha = true;
        cargando.setValue(true);

        repositorio.obtenerInventarios(new RespuestaCallback<List<Inventario>>() {
            @Override
            public void alCompletar(List<Inventario> lista) {
                cargando.setValue(false);
                inventarios.setValue(lista);
                asegurarQueHayUnoActivo(lista);
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    /**
     * Elige uno si no habia ninguno, o si el guardado ya no existe.
     *
     * Pasa al abrir la app por primera vez tras la actualizacion, y tambien si
     * alguien borro desde otro movil el inventario que este tenia seleccionado.
     */
    private void asegurarQueHayUnoActivo(List<Inventario> lista) {
        if (lista.isEmpty()) return;

        int guardado = activo();
        for (Inventario inventario : lista) {
            if (inventario.getId() == guardado) {
                // Sigue existiendo, pero pudo cambiarle el nombre en otro sitio.
                Preferencias.obtener().guardarInventarioActivo(
                        inventario.getId(), inventario.getNombre());
                return;
            }
        }

        Inventario primero = lista.get(0);
        Preferencias.obtener().guardarInventarioActivo(
                primero.getId(), primero.getNombre());
        // Solo se avisa si antes habia otro: en el primer arranque no hay cambio
        // que anunciar, simplemente se empieza en alguno.
        if (guardado != Preferencias.SIN_INVENTARIO) {
            activoCambiado.setValue(new Evento<>(primero.getId()));
        }
    }

    /** Cambia el inventario con el que se trabaja. */
    public void elegir(Inventario inventario) {
        if (inventario.getId() == activo()) return;

        Preferencias.obtener().guardarInventarioActivo(
                inventario.getId(), inventario.getNombre());
        activoCambiado.setValue(new Evento<>(inventario.getId()));
    }

    public void crear(String nombre) {
        if (Boolean.TRUE.equals(cargando.getValue())) return;
        cargando.setValue(true);

        repositorio.crearInventario(nombre, new RespuestaCallback<Inventario>() {
            @Override
            public void alCompletar(Inventario creado) {
                cargando.setValue(false);
                cargar();
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }

    public void renombrar(Inventario inventario, String nombre) {
        if (Boolean.TRUE.equals(cargando.getValue())) return;
        cargando.setValue(true);

        repositorio.renombrarInventario(inventario.getId(), nombre,
                new RespuestaCallback<Void>() {
                    @Override
                    public void alCompletar(Void ignorado) {
                        cargando.setValue(false);
                        // Si era el activo, su nombre en la barra debe cambiar tambien.
                        if (inventario.getId() == activo()) {
                            Preferencias.obtener().guardarInventarioActivo(
                                    inventario.getId(), nombre);
                        }
                        cargar();
                    }

                    @Override
                    public void alFallar(String error) {
                        cargando.setValue(false);
                        mensaje.setValue(new Evento<>(error));
                    }
                });
    }

    /**
     * Borra un inventario. El servidor lo rechaza si todavia tiene productos, y ese
     * mensaje es el que se le ensena al usuario.
     */
    public void eliminar(Inventario inventario) {
        if (Boolean.TRUE.equals(cargando.getValue())) return;
        cargando.setValue(true);

        repositorio.eliminarInventario(inventario.getId(), new RespuestaCallback<Void>() {
            @Override
            public void alCompletar(Void ignorado) {
                cargando.setValue(false);
                // Su copia local ya no vale para nada y no debe reaparecer.
                repositorio.olvidarInventario(inventario.getId());
                cargar();
            }

            @Override
            public void alFallar(String error) {
                cargando.setValue(false);
                mensaje.setValue(new Evento<>(error));
            }
        });
    }
}
