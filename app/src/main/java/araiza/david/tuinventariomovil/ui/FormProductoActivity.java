package araiza.david.tuinventariomovil.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.io.File;
import java.io.IOException;

import araiza.david.tuinventariomovil.BuildConfig;
import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.data.model.UnidadMedida;
import araiza.david.tuinventariomovil.databinding.ActivityFormProductoBinding;
import araiza.david.tuinventariomovil.util.FuenteImagen;
import araiza.david.tuinventariomovil.util.Ui;
import araiza.david.tuinventariomovil.util.Unidades;

/**
 * Base del formulario de producto: imagen, validaciones y guardado.
 *
 * La creacion y la edicion comparten practicamente todo; solo cambian el titulo,
 * el boton secundario y si el codigo de barras se puede escribir.
 */
public abstract class FormProductoActivity extends AppCompatActivity {

    private static final String AUTORIDAD_FICHEROS =
            BuildConfig.APPLICATION_ID + ".fileprovider";
    private static final String ESTADO_URI_FOTO = "uriFotoPendiente";

    protected ActivityFormProductoBinding vista;
    protected ProductoFormViewModel modelo;

    /** Uri donde la camara escribe la foto; sobrevive a que el sistema mate el proceso. */
    @Nullable
    private Uri uriFotoPendiente;

    // -------------------------------------------------------- contratos externos

    private final ActivityResultLauncher<Uri> camara = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), exito -> {
                if (Boolean.TRUE.equals(exito) && uriFotoPendiente != null) {
                    modelo.procesarImagen(uriFotoPendiente);
                }
                uriFotoPendiente = null;
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> galeria =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) modelo.procesarImagen(uri);
            });

    private final ActivityResultLauncher<ScanOptions> escaner = registerForActivityResult(
            new ScanContract(), resultado -> {
                String codigo = resultado != null ? resultado.getContents() : null;
                if (codigo != null && !codigo.trim().isEmpty()) {
                    escribirCodigo(codigo.trim());
                }
            });

    private final ActivityResultLauncher<String> permisoCamara = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), concedido -> {
                if (Boolean.TRUE.equals(concedido)) {
                    abrirCamara();
                } else {
                    Ui.aviso(vista.getRoot(), getString(R.string.msg_permiso_camara));
                }
            });

    // ---------------------------------------------------------- configuracion

    @StringRes
    protected abstract int tituloPantalla();

    @StringRes
    protected abstract int textoBotonGuardar();

    @StringRes
    protected abstract int textoBotonSecundario();

    /** El codigo de barras solo es editable al crear: es la clave del producto. */
    protected abstract boolean codigoEditable();

    protected abstract void alPulsarGuardar(String nombre, double precio, int stock,
                                            String descripcion, String codigo);

    protected abstract void alPulsarSecundario();

    // ------------------------------------------------------------ ciclo de vida

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityFormProductoBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        if (savedInstanceState != null) {
            String guardada = savedInstanceState.getString(ESTADO_URI_FOTO);
            if (guardada != null) uriFotoPendiente = Uri.parse(guardada);
        }

        modelo = new ViewModelProvider(this).get(ProductoFormViewModel.class);

        prepararTextos();
        prepararListeners();
        observarModelo();
        pintarUnidad();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (uriFotoPendiente != null) {
            outState.putString(ESTADO_URI_FOTO, uriFotoPendiente.toString());
        }
    }

    private void prepararTextos() {
        vista.tvTitulo.setText(tituloPantalla());
        vista.btnGuardar.setText(textoBotonGuardar());
        vista.btnSecundario.setText(textoBotonSecundario());

        if (!codigoEditable()) {
            vista.layoutCodeBarras.setHint(getString(R.string.hint_codigo_no_editable));
            vista.layoutCodeBarras.setEndIconMode(
                    com.google.android.material.textfield.TextInputLayout.END_ICON_NONE);
            vista.txtCodeBarras.setEnabled(false);
            vista.txtCodeBarras.setFocusable(false);
        }
    }

    private void prepararListeners() {
        vista.btnAtras.setOnClickListener(v -> salirConfirmando());
        vista.imagenProducto.setOnClickListener(v -> mostrarOpcionesDeImagen());
        vista.btnGuardar.setOnClickListener(v -> validarYGuardar());
        vista.btnUnidad.setOnClickListener(v -> elegirUnidad());
        vista.btnSecundario.setOnClickListener(v -> alPulsarSecundario());

        if (codigoEditable()) {
            vista.layoutCodeBarras.setEndIconOnClickListener(v -> lanzarEscanerDeCodigo());
            vigilarCodigoRepetido();
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salirConfirmando();
            }
        });
    }

    /**
     * Comprueba contra la copia local, segun se escribe, si el codigo ya existe.
     *
     * El servidor tambien lo rechaza, pero recibir el error despues de rellenar toda
     * la ficha es tarde; y sin aviso es facil dar de alta un repetido creyendo que
     * el producto no estaba.
     */
    private void vigilarCodigoRepetido() {
        vista.txtCodeBarras.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                modelo.comprobarCodigo(s != null ? s.toString() : null);
            }
        });
    }

    private void avisarDeCodigoRepetido(@Nullable Producto ocupante) {
        if (ocupante == null || !codigoEditable()) {
            // Solo se limpia el aviso de duplicado; los errores de validacion los
            // pone y quita el propio guardado.
            if (avisoDeCodigoVisible) {
                vista.layoutCodeBarras.setError(null);
                avisoDeCodigoVisible = false;
            }
            return;
        }

        avisoDeCodigoVisible = true;
        vista.layoutCodeBarras.setError(getString(ocupante.isEnPapelera()
                ? R.string.error_codigo_en_papelera
                : R.string.error_codigo_repetido));

        if (ocupante.getId() == null) return;

        // Casi siempre lo que se queria era ese producto, no crear otro.
        Snackbar.make(vista.getRoot(),
                        getString(R.string.msg_codigo_ya_usado, ocupante.getNombre()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.accion_abrir_ficha, v -> {
                    Intent intent = new Intent(this, DetalleProductoActivity.class);
                    intent.putExtra(DetalleProductoActivity.EXTRA_ID, ocupante.getId());
                    startActivity(intent);
                })
                .show();
    }

    /** Evita borrar un error de validacion que puso el guardado. */
    private boolean avisoDeCodigoVisible;

    /** Lista cerrada: con texto libre acabarian conviviendo "caja", "Cajas" y "cj". */
    private void elegirUnidad() {
        UnidadMedida[] unidades = UnidadMedida.values();
        int actual = 0;
        for (int i = 0; i < unidades.length; i++) {
            if (unidades[i] == modelo.unidad()) actual = i;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.titulo_elegir_unidad)
                .setSingleChoiceItems(Unidades.nombres(this), actual, (dialogo, indice) -> {
                    modelo.cambiarUnidad(unidades[indice]);
                    pintarUnidad();
                    dialogo.dismiss();
                })
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    protected void pintarUnidad() {
        vista.btnUnidad.setText(getString(R.string.formato_unidad_boton,
                Unidades.nombre(this, modelo.unidad())));
    }

    private void observarModelo() {
        modelo.guardando().observe(this, ocupado -> {
            boolean activo = Boolean.TRUE.equals(ocupado);
            vista.progressBar.setVisibility(activo ? View.VISIBLE : View.GONE);
            vista.btnGuardar.setEnabled(!activo);
            vista.btnSecundario.setEnabled(!activo);
        });

        modelo.procesandoImagen().observe(this, procesando -> {
            boolean activo = Boolean.TRUE.equals(procesando);
            vista.progressImagen.setVisibility(activo ? View.VISIBLE : View.GONE);
            vista.imagenProducto.setEnabled(!activo);
        });

        modelo.vistaPrevia().observe(this, this::pintarVistaPrevia);

        // Al cargar un producto para editarlo llega su unidad guardada.
        modelo.producto().observe(this, producto -> pintarUnidad());

        modelo.codigoOcupado().observe(this, this::avisarDeCodigoRepetido);

        modelo.mensaje().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });

        modelo.terminado().observe(this, evento -> {
            Boolean cerrar = evento != null ? evento.consumir() : null;
            if (cerrar != null) finish();
        });
    }

    private void pintarVistaPrevia(@Nullable FuenteImagen fuente) {
        if (fuente == null || !fuente.hay()) {
            Glide.with(this).clear(vista.imagenProducto);
            vista.imagenProducto.setImageResource(R.drawable.ic_agregar_foto);
            vista.imagenProducto.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            // El icono de marcador de posicion sí se tiñe para que contraste con
            // el fondo de la tarjeta.
            vista.imagenProducto.setColorFilter(obtenerColorDeIcono());
            return;
        }
        // Una foto real nunca debe llevar tinte encima o se ve como una mancha
        // de color solido.
        vista.imagenProducto.clearColorFilter();
        // Encuadre completo y no recortado: recortando, una foto vertical se veia
        // ampliada por el centro y no dejaba comprobar que se habia hecho bien.
        vista.imagenProducto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // La fuente puede ser la foto ya guardada en el servidor o la que el
        // usuario acaba de hacer y aun no se ha subido; Glide carga las dos igual.
        Glide.with(this)
                .load(fuente.modelo())
                .signature(fuente.firma())
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .error(R.drawable.ic_agregar_foto)
                .fitCenter()
                .into(vista.imagenProducto);
    }

    private int obtenerColorDeIcono() {
        TypedValue valor = new TypedValue();
        if (getTheme().resolveAttribute(
                com.google.android.material.R.attr.colorOnSurface, valor, true)) {
            return valor.data != 0
                    ? valor.data
                    : ContextCompat.getColor(this, valor.resourceId);
        }
        return ContextCompat.getColor(this, R.color.marca);
    }

    // ------------------------------------------------------------------ imagen

    private void mostrarOpcionesDeImagen() {
        boolean hayImagen = modelo.hayImagen();
        CharSequence[] opciones = hayImagen
                ? new CharSequence[]{
                getString(R.string.opcion_camara),
                getString(R.string.opcion_galeria),
                getString(R.string.opcion_quitar_imagen)}
                : new CharSequence[]{
                getString(R.string.opcion_camara),
                getString(R.string.opcion_galeria)};

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.seleccionar_imagen)
                .setItems(opciones, (dialogo, indice) -> {
                    if (indice == 0) {
                        pedirCamara();
                    } else if (indice == 1) {
                        galeria.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    } else {
                        modelo.quitarImagen();
                    }
                })
                .show();
    }

    private void pedirCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            abrirCamara();
        } else {
            permisoCamara.launch(Manifest.permission.CAMERA);
        }
    }

    private void abrirCamara() {
        try {
            // Directorio interno expuesto por el FileProvider: no requiere permisos
            // de almacenamiento y el sistema puede limpiarlo.
            File carpeta = new File(getFilesDir(), "fotos");
            if (!carpeta.exists() && !carpeta.mkdirs()) {
                Ui.aviso(vista.getRoot(), getString(R.string.msg_imagen_error));
                return;
            }
            File archivo = File.createTempFile("producto_", ".jpg", carpeta);
            uriFotoPendiente = FileProvider.getUriForFile(this, AUTORIDAD_FICHEROS, archivo);
            camara.launch(uriFotoPendiente);
        } catch (IOException | IllegalArgumentException e) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_imagen_error));
        } catch (android.content.ActivityNotFoundException e) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_sin_camara));
        }
    }

    protected void escribirCodigo(String codigo) {
        vista.txtCodeBarras.setText(codigo);
    }

    /** Abre el lector para rellenar el campo de codigo de barras. */
    protected void lanzarEscanerDeCodigo() {
        escaner.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                .setPrompt(getString(R.string.prompt_escaneo))
                .setBeepEnabled(true)
                .setOrientationLocked(false)
                .setBarcodeImageEnabled(false));
    }

    // -------------------------------------------------------------- validacion

    private void validarYGuardar() {
        vista.layoutNombre.setError(null);
        vista.layoutPrecio.setError(null);
        vista.layoutStock.setError(null);
        vista.layoutCodeBarras.setError(null);

        String nombre = Ui.texto(vista.txtNombre);
        String descripcion = Ui.texto(vista.txtDescripcion);
        String codigo = Ui.texto(vista.txtCodeBarras);

        if (nombre.isEmpty()) {
            marcarError(vista.layoutNombre, R.string.error_campo_requerido);
            return;
        }
        if (codigo.isEmpty()) {
            marcarError(vista.layoutCodeBarras, R.string.error_campo_requerido);
            return;
        }

        Double precio = leerPrecio();
        if (precio == null) return;

        Integer stock = leerStock();
        if (stock == null) return;

        // Ultima barrera antes de mandarlo: el servidor lo rechazaria igual, pero
        // asi el mensaje sale al instante y senala el campo.
        Producto ocupante = modelo.codigoOcupado().getValue();
        if (ocupante != null && codigoEditable()) {
            avisarDeCodigoRepetido(ocupante);
            return;
        }

        alPulsarGuardar(nombre, precio, stock, descripcion, codigo);
    }

    @Nullable
    private Double leerPrecio() {
        String texto = Ui.texto(vista.txtPrecio);
        if (texto.isEmpty()) {
            marcarError(vista.layoutPrecio, R.string.error_campo_requerido);
            return null;
        }
        try {
            double valor = Double.parseDouble(texto);
            if (valor < 0) {
                marcarError(vista.layoutPrecio, R.string.error_precio_negativo);
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            marcarError(vista.layoutPrecio, R.string.error_precio_invalido);
            return null;
        }
    }

    @Nullable
    private Integer leerStock() {
        String texto = Ui.texto(vista.txtStock);
        if (texto.isEmpty()) {
            marcarError(vista.layoutStock, R.string.error_campo_requerido);
            return null;
        }
        try {
            int valor = Integer.parseInt(texto);
            if (valor < 0) {
                marcarError(vista.layoutStock, R.string.error_stock_negativo);
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            marcarError(vista.layoutStock, R.string.error_stock_invalido);
            return null;
        }
    }

    private void marcarError(com.google.android.material.textfield.TextInputLayout campo,
                             @StringRes int mensaje) {
        campo.setError(getString(mensaje));
        campo.requestFocus();
    }

    // ---------------------------------------------------------------- salida

    /** Avisa antes de descartar lo que el usuario haya escrito. */
    protected void salirConfirmando() {
        if (!hayCambiosSinGuardar()) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogo_descartar_titulo)
                .setMessage(R.string.dialogo_descartar_msg)
                .setPositiveButton(R.string.dialogo_descartar_salir, (d, w) -> finish())
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    protected abstract boolean hayCambiosSinGuardar();
}
