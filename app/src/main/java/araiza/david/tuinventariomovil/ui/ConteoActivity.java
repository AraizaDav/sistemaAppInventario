package araiza.david.tuinventariomovil.ui;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.List;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.model.Conteo;
import araiza.david.tuinventariomovil.databinding.ActivityConteoBinding;
import araiza.david.tuinventariomovil.ui.adapter.ConteoAdapter;
import araiza.david.tuinventariomovil.util.Ui;
import araiza.david.tuinventariomovil.util.Vibracion;

/**
 * Recuento fisico del inventario.
 *
 * Se escanea producto tras producto y cada lectura suma una unidad. Al terminar,
 * la pantalla enfrenta lo contado con lo registrado y solo escribe en el servidor
 * lo que no cuadra: un producto contado que coincide no genera ninguna peticion.
 */
public class ConteoActivity extends AppCompatActivity implements ConteoAdapter.Acciones {

    private ActivityConteoBinding vista;
    private ConteoViewModel modelo;
    private ConteoAdapter adaptador;

    /** Si el lector vuelve a abrirse solo tras cada lectura. */
    private boolean escaneoContinuo;

    private final ActivityResultLauncher<ScanOptions> escaner =
            registerForActivityResult(new ScanContract(), this::alEscanear);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityConteoBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        // Un recuento son minutos de escanear sin tocar la pantalla, y el movil se
        // apagaba cada poco obligando a desbloquearlo con las manos ocupadas.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        escaneoContinuo = Preferencias.obtener().escaneoContinuo();
        modelo = new ViewModelProvider(this).get(ConteoViewModel.class);

        prepararToolbar();
        prepararLista();
        prepararAcciones();
        observarModelo();
        modelo.reanudarSiHayGuardado();
    }

    private void prepararToolbar() {
        setSupportActionBar(vista.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        vista.toolbar.setNavigationOnClickListener(v -> salirConfirmando());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salirConfirmando();
            }
        });
    }

    private void prepararLista() {
        adaptador = new ConteoAdapter(this);
        vista.listaConteo.setLayoutManager(new LinearLayoutManager(this));
        vista.listaConteo.setAdapter(adaptador);
    }

    private void prepararAcciones() {
        vista.btnEscanearConteo.setOnClickListener(v -> lanzarEscaner());
        vista.btnAplicarConteo.setOnClickListener(v -> confirmarAplicar());
    }

    private void observarModelo() {
        modelo.lineas().observe(this, this::mostrarLineas);

        modelo.mensaje().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });

        modelo.escaneado().observe(this, evento -> {
            var producto = evento != null ? evento.consumir() : null;
            if (producto == null) return;
            // Confirmacion corta: durante un conteo se mira el estante, no la
            // pantalla, asi que la vibracion es lo que de verdad se percibe.
            Vibracion.breve(this);
            Ui.aviso(vista.getRoot(), getString(R.string.conteo_sumado,
                    producto.getNombre()));
            vista.listaConteo.scrollToPosition(0);
        });

        modelo.aplicando().observe(this, aplicando -> {
            boolean activo = Boolean.TRUE.equals(aplicando);
            vista.progressConteo.setVisibility(activo ? View.VISIBLE : View.GONE);
            vista.btnAplicarConteo.setEnabled(!activo && modelo.descuadres() > 0);
            vista.btnEscanearConteo.setEnabled(!activo);
        });

        modelo.reanudado().observe(this, evento -> {
            Integer productos = evento != null ? evento.consumir() : null;
            if (productos == null) return;
            // Sin aviso, encontrarse la lista llena al abrir pareceria un fallo.
            Ui.aviso(vista.getRoot(), getResources().getQuantityString(
                    R.plurals.conteo_reanudado, productos, productos));
        });

        modelo.aplicado().observe(this, evento -> {
            Integer corregidos = evento != null ? evento.consumir() : null;
            if (corregidos == null) return;

            if (corregidos == 0) {
                Ui.aviso(vista.getRoot(), getString(R.string.conteo_sin_cambios));
            } else {
                Ui.aviso(vista.getRoot(), getResources().getQuantityString(
                        R.plurals.conteo_aplicado, corregidos, corregidos));
            }
        });
    }

    private void mostrarLineas(List<Conteo.Linea> lineas) {
        adaptador.submitList(lineas, () -> {
            boolean vacio = lineas.isEmpty();
            vista.estadoVacioConteo.setVisibility(vacio ? View.VISIBLE : View.GONE);
            vista.listaConteo.setVisibility(vacio ? View.GONE : View.VISIBLE);
        });

        vista.tvResumenConteo.setText(getString(R.string.conteo_resumen,
                modelo.productosContados(), modelo.unidadesContadas(), modelo.descuadres()));
        vista.btnAplicarConteo.setEnabled(
                modelo.descuadres() > 0 && !Boolean.TRUE.equals(modelo.aplicando().getValue()));
    }

    // ------------------------------------------------------------------ escaner

    private void lanzarEscaner() {
        escaner.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                .setPrompt(getString(R.string.conteo_prompt))
                .setBeepEnabled(true)
                .setOrientationLocked(false)
                .setBarcodeImageEnabled(false));
    }

    private void alEscanear(ScanIntentResult resultado) {
        String codigo = resultado != null ? resultado.getContents() : null;

        // Contenido vacio significa que el usuario cerro el lector con Atras. Es la
        // unica forma de salir del escaneo continuo, asi que no se reabre.
        if (codigo == null || codigo.trim().isEmpty()) return;

        modelo.escanear(codigo.trim());

        if (escaneoContinuo) {
            // Se aplaza en vez de lanzarlo aqui mismo: reentrar en el lector desde
            // su propio resultado deja la pantalla anterior a medio restaurar.
            vista.getRoot().post(this::lanzarEscaner);
        }
    }

    // -------------------------------------------------------------------- menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_conteo, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem continuo = menu.findItem(R.id.action_escaneo_continuo);
        if (continuo != null) continuo.setChecked(escaneoContinuo);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_escaneo_continuo) {
            escaneoContinuo = !escaneoContinuo;
            item.setChecked(escaneoContinuo);
            Preferencias.obtener().guardarEscaneoContinuo(escaneoContinuo);

            if (escaneoContinuo) {
                Ui.aviso(vista.getRoot(), getString(R.string.conteo_continuo_activado));
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ----------------------------------------------------------------- acciones

    @Override
    public void alCambiar(@NonNull Conteo.Linea linea, int delta) {
        modelo.ajustar(linea, delta);
    }

    @Override
    public void alPulsar(@NonNull Conteo.Linea linea) {
        // Escribir la cantidad a mano es mas rapido que pulsar treinta veces el mas.
        EditText campo = new EditText(this);
        campo.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        campo.setText(String.valueOf(linea.contado()));
        campo.setSelectAllOnFocus(true);

        new MaterialAlertDialogBuilder(this)
                .setTitle(linea.producto().getNombre())
                .setMessage(getString(R.string.conteo_fijar_mensaje, linea.registrado()))
                .setView(campo)
                .setPositiveButton(R.string.accion_guardar, (d, w) -> {
                    Integer cantidad = leerEntero(campo);
                    if (cantidad != null) modelo.fijar(linea, cantidad);
                })
                .setNeutralButton(R.string.conteo_quitar, (d, w) -> modelo.quitar(linea))
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    private static Integer leerEntero(EditText campo) {
        try {
            return Integer.parseInt(campo.getText().toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void confirmarAplicar() {
        int descuadres = modelo.descuadres();
        if (descuadres == 0) {
            Ui.aviso(vista.getRoot(), getString(R.string.conteo_sin_cambios));
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.conteo_aplicar)
                .setMessage(getResources().getQuantityString(
                        R.plurals.conteo_confirmar, descuadres, descuadres))
                .setPositiveButton(R.string.dialogo_si, (d, w) -> modelo.aplicar())
                .setNegativeButton(R.string.dialogo_no, null)
                .show();
    }

    /** Salir con un conteo a medias tira todo el trabajo: se pregunta antes. */
    private void salirConfirmando() {
        if (modelo.vacio()) {
            finish();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.conteo_salir_titulo)
                .setMessage(R.string.conteo_salir_mensaje)
                .setPositiveButton(R.string.dialogo_descartar_salir, (d, w) -> finish())
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }
}
