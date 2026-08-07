package araiza.david.tuinventariomovil.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.model.LoginResponse;
import araiza.david.tuinventariomovil.data.model.Rol;
import araiza.david.tuinventariomovil.util.Evento;

/**
 * Autenticacion. Al vivir fuera de la Activity, girar el telefono en mitad del
 * login ya no deja el boton bloqueado ni dispara una segunda peticion.
 */
public class LoginViewModel extends AndroidViewModel {

    private final ProductoRepository repositorio = ProductoRepository.obtener();

    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Rol>> acceso = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> error = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Boolean> cargando() {
        return cargando;
    }

    public LiveData<Evento<Rol>> acceso() {
        return acceso;
    }

    public LiveData<Evento<String>> error() {
        return error;
    }

    public void iniciarSesion(String usuario, String password) {
        if (Boolean.TRUE.equals(cargando.getValue())) return;
        cargando.setValue(true);

        repositorio.login(usuario, password, new RespuestaCallback<LoginResponse>() {
            @Override
            public void alCompletar(LoginResponse respuesta) {
                cargando.setValue(false);

                Rol rol = Rol.desde(respuesta.getRol());
                if (rol == Rol.DESCONOCIDO) {
                    String detalle = respuesta.getMensaje();
                    error.setValue(new Evento<>(
                            detalle != null && !detalle.trim().isEmpty()
                                    ? detalle
                                    : getApplication().getString(R.string.error_rol_desconocido)));
                    return;
                }
                acceso.setValue(new Evento<>(rol));
            }

            @Override
            public void alFallar(String mensaje) {
                cargando.setValue(false);
                error.setValue(new Evento<>(mensaje));
            }
        });
    }
}
