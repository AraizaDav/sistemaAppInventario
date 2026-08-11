package araiza.david.tuinventariomovil.ui;

import android.Manifest;
import android.content.Intent;
import android.content.res.TypedArray;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import araiza.david.tuinventariomovil.BuildConfig;
import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.ProductoRepository;
import araiza.david.tuinventariomovil.data.RespuestaCallback;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.api.RetrofitClient;
import araiza.david.tuinventariomovil.data.model.VersionInventario;
import araiza.david.tuinventariomovil.data.model.Rol;
import araiza.david.tuinventariomovil.databinding.ActivityAjustesBinding;
import araiza.david.tuinventariomovil.util.AvisoStock;
import araiza.david.tuinventariomovil.util.Ui;


/**
 * Ajustes de la app: apariencia, umbral de stock bajo y direccion del servidor.
 *
 * Poder cambiar la direccion aqui evita tener que recompilar cada vez que cambia
 * el tunel del backend.
 */
public class AjustesActivity extends AppCompatActivity {

    private ActivityAjustesBinding vista;
    private Preferencias preferencias;
    private SessionManager sesion;

    // Se declara despues de las vistas a proposito: un inicializador de campo no
    // puede referirse a campos declarados mas abajo.
    private final ActivityResultLauncher<String> permisoNotificaciones =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    concedido -> {
                        if (Boolean.TRUE.equals(concedido)) {
                            activarAvisoDiario();
                        } else {
                            vista.switchAvisoDiario.setChecked(false);
                            preferencias.guardarAvisoDiario(false);
                            Ui.aviso(vista.getRoot(),
                                    getString(R.string.msg_aviso_diario_sin_permiso));
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityAjustesBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        preferencias = Preferencias.obtener();
        sesion = new SessionManager(this);

        setSupportActionBar(vista.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        vista.toolbar.setNavigationOnClickListener(v -> finish());

        mostrarSesion();
        prepararTema();
        prepararUmbral();
        prepararAvisoDiario();
        prepararServidor();
        prepararCerrarSesion();

        vista.tvVersion.setText(getString(R.string.formato_version, BuildConfig.VERSION_NAME));
    }

    @Override
    protected void onPause() {
        super.onPause();
        // El umbral ya se guarda segun se escribe; la direccion del servidor no,
        // para no rehacer el cliente HTTP con cada tecla.
        guardarServidor();
    }

    private void mostrarSesion() {
        vista.tvUsuario.setText(sesion.usuario());
        vista.tvRol.setText(sesion.rol() == Rol.ADMIN
                ? R.string.rol_administrador : R.string.rol_usuario);
    }

    // --------------------------------------------------------------------- tema

    private void prepararTema() {
        int actual = preferencias.tema();
        if (actual == Preferencias.TEMA_CLARO) {
            vista.temaClaro.setChecked(true);
        } else if (actual == Preferencias.TEMA_OSCURO) {
            vista.temaOscuro.setChecked(true);
        } else {
            vista.temaSistema.setChecked(true);
        }

        vista.grupoTema.setOnCheckedChangeListener((grupo, id) -> {
            int elegido;
            if (id == R.id.temaClaro) {
                elegido = Preferencias.TEMA_CLARO;
            } else if (id == R.id.temaOscuro) {
                elegido = Preferencias.TEMA_OSCURO;
            } else {
                elegido = Preferencias.TEMA_SISTEMA;
            }
            if (elegido != preferencias.tema()) {
                // setDefaultNightMode recrea la Activity: los cambios pendientes de
                // los campos de texto deben guardarse antes.
                guardarUmbral();
                guardarServidor();
                preferencias.guardarTema(elegido);
            }
        });
    }

    // ------------------------------------------------------------------- umbral

    private void prepararUmbral() {
        vista.txtUmbral.setText(String.valueOf(preferencias.umbralStockBajo()));

        // Se valida y se guarda segun se escribe: antes un valor invalido se
        // descartaba en silencio y el usuario creia haberlo guardado.
        vista.txtUmbral.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                guardarUmbral();
            }
        });
    }

    /** @return false si lo escrito no es un umbral utilizable. */
    private boolean guardarUmbral() {
        String texto = Ui.texto(vista.txtUmbral);

        if (texto.isEmpty()) {
            vista.layoutUmbral.setError(getString(R.string.error_campo_requerido));
            return false;
        }

        int valor;
        try {
            valor = Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            vista.layoutUmbral.setError(getString(R.string.error_umbral_invalido));
            return false;
        }

        // Cero dejaria el aviso sin sentido: un producto con cero unidades ya se
        // marca como agotado, que es un estado distinto.
        if (valor < 1) {
            vista.layoutUmbral.setError(getString(R.string.error_umbral_minimo));
            return false;
        }

        vista.layoutUmbral.setError(null);
        preferencias.guardarUmbralStockBajo(valor);
        return true;
    }

    // ------------------------------------------------------------- aviso diario

    /**
     * Interruptor del recordatorio diario.
     *
     * Desde Android 13 hace falta permiso explicito de notificaciones, asi que no
     * basta con guardar la preferencia: si el usuario lo deniega, el interruptor
     * vuelve atras en lugar de quedarse encendido prometiendo avisos que no van a
     * llegar.
     */
    private void prepararAvisoDiario() {
        vista.switchAvisoDiario.setChecked(preferencias.avisoDiarioActivo());

        vista.switchAvisoDiario.setOnCheckedChangeListener((boton, activo) -> {
            if (!boton.isPressed()) return;

            if (!activo) {
                preferencias.guardarAvisoDiario(false);
                AvisoStock.cancelar(this);
                return;
            }

            if (AvisoStock.puedeNotificar(this)) {
                activarAvisoDiario();
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                // En versiones antiguas no hay permiso que pedir: el usuario las
                // desactivo desde los ajustes del sistema.
                vista.switchAvisoDiario.setChecked(false);
                Ui.aviso(vista.getRoot(), getString(R.string.msg_aviso_diario_sin_permiso));
            }
        });
    }

    private void activarAvisoDiario() {
        preferencias.guardarAvisoDiario(true);
        AvisoStock.programar(this);
        Ui.aviso(vista.getRoot(), getString(R.string.msg_aviso_diario_activado));
    }

    // ----------------------------------------------------------------- servidor

    private void prepararServidor() {
        // Apuntar la app a otro servidor es administracion pura: si alguien la toca
        // sin querer, la app deja de funcionar y no hay forma evidente de saber por
        // que. El rol de consulta ni siquiera ve la seccion.
        if (!sesion.rol().esAdmin()) {
            vista.tituloServidor.setVisibility(View.GONE);
            vista.tarjetaServidor.setVisibility(View.GONE);
            return;
        }

        vista.txtServidor.setText(preferencias.urlServidor());
        vista.layoutServidor.setHelperText(preferencias.usaUrlPersonalizada()
                ? getString(R.string.servidor_personalizado)
                : getString(R.string.servidor_por_defecto));

        vista.btnRestaurarServidor.setOnClickListener(v -> {
            if (preferencias.guardarUrlServidor(null)) {
                aplicarCambioDeServidor();
            }
            vista.txtServidor.setText(preferencias.urlPorDefecto());
            vista.layoutServidor.setHelperText(getString(R.string.servidor_por_defecto));
            vista.layoutServidor.setError(null);
        });

        vista.btnProbarConexion.setOnClickListener(v -> {
            if (!guardarServidor()) return;
            probarConexion();
        });
    }

    /** @return false si la direccion escrita no es valida. */
    private boolean guardarServidor() {
        // Con la seccion oculta no hay nada que guardar, y leer el campo vacio
        // borraria la direccion configurada.
        if (vista.tarjetaServidor.getVisibility() != View.VISIBLE) return true;

        String escrita = Ui.texto(vista.txtServidor);
        if (escrita.isEmpty()) {
            vista.layoutServidor.setError(null);
            return true;
        }

        if (!Preferencias.urlValida(escrita)) {
            vista.layoutServidor.setError(getString(R.string.error_url_invalida));
            return false;
        }

        vista.layoutServidor.setError(null);
        if (preferencias.guardarUrlServidor(escrita)) {
            aplicarCambioDeServidor();
            vista.layoutServidor.setHelperText(preferencias.usaUrlPersonalizada()
                    ? getString(R.string.servidor_personalizado)
                    : getString(R.string.servidor_por_defecto));
        }
        return true;
    }

    private void aplicarCambioDeServidor() {
        // El cliente HTTP y los datos en memoria pertenecen al servidor anterior.
        RetrofitClient.reiniciar();
        ProductoRepository.obtener().invalidarCache();
    }

    private void probarConexion() {
        vista.estadoConexion.setVisibility(View.VISIBLE);
        vista.progressConexion.setVisibility(View.VISIBLE);
        vista.btnProbarConexion.setEnabled(false);
        vista.tvEstadoConexion.setText(R.string.conexion_probando);
        vista.tvEstadoConexion.setTextColor(colorDeTextoSecundario());

        // Basta con el resumen: confirma que el servidor responde y cuantos
        // productos tiene sin descargar el inventario solo para probar la conexion.
        ProductoRepository.obtener().comprobarConexion(
                new RespuestaCallback<VersionInventario>() {
                    @Override
                    public void alCompletar(VersionInventario estado) {
                        terminarPrueba();
                        vista.tvEstadoConexion.setText(getResources().getQuantityString(
                                R.plurals.conexion_correcta, estado.activos(), estado.activos()));
                        vista.tvEstadoConexion.setTextColor(getColor(R.color.estado_ok));
                    }

                    @Override
                    public void alFallar(String error) {
                        terminarPrueba();
                        vista.tvEstadoConexion.setText(error);
                        vista.tvEstadoConexion.setTextColor(getColor(R.color.peligro));
                    }
                });
    }

    private void terminarPrueba() {
        vista.progressConexion.setVisibility(View.GONE);
        vista.btnProbarConexion.setEnabled(true);
    }

    /**
     * textColorSecondary es un ColorStateList, no un color suelto: resolverlo con
     * ContextCompat.getColor() sobre su resourceId fallaba.
     */
    private int colorDeTextoSecundario() {
        TypedArray atributos = getTheme().obtainStyledAttributes(
                new int[]{android.R.attr.textColorSecondary});
        try {
            return atributos.getColor(0, ContextCompat.getColor(this, R.color.texto_suave));
        } finally {
            atributos.recycle();
        }
    }

    // ------------------------------------------------------------------- sesion

    private void prepararCerrarSesion() {
        vista.btnCerrarSesion.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogo_cerrar_sesion_titulo)
                .setMessage(R.string.dialogo_cerrar_sesion_msg)
                .setPositiveButton(R.string.dialogo_si, (d, w) -> cerrarSesion())
                .setNegativeButton(R.string.accion_cancelar, null)
                .show());
    }

    private void cerrarSesion() {
        sesion.cerrarSesion();
        // Se borra la copia local, no solo su firma: dejar el inventario en el
        // movil despues de salir permitiria verlo al siguiente que entre.
        ProductoRepository.obtener().limpiar();
        // Y tambien cual estaba elegido: el siguiente en entrar empieza por el
        // suyo, no por donde se quedo el anterior.
        preferencias.olvidarInventarioActivo();

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @NonNull
    public static Intent intent(@NonNull android.content.Context contexto) {
        return new Intent(contexto, AjustesActivity.class);
    }
}
