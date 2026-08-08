package araiza.david.tuinventariomovil.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.databinding.ActivityInventariosBinding;
import araiza.david.tuinventariomovil.ui.adapter.InventarioAdapter;
import araiza.david.tuinventariomovil.util.Ui;

/**
 * Inventarios independientes.
 *
 * Elegir uno cambia con que catalogo trabaja toda la app. Al volver, la pantalla
 * anterior recarga si el activo cambio: seguir mostrando los productos del
 * inventario anterior seria la peor forma de enterarse.
 */
public class InventariosActivity extends AppCompatActivity implements InventarioAdapter.Acciones {

    /** Se devuelve para que quien nos abrio sepa que tiene que recargar. */
    public static final String EXTRA_CAMBIO = "INVENTARIO_CAMBIO";

    private ActivityInventariosBinding vista;
    private InventariosViewModel modelo;
    private InventarioAdapter adaptador;

    private boolean huboCambio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityInventariosBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        setSupportActionBar(vista.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        vista.toolbar.setNavigationOnClickListener(v -> salir());

        modelo = new ViewModelProvider(this).get(InventariosViewModel.class);

        adaptador = new InventarioAdapter(this);
        vista.listaInventarios.setLayoutManager(new LinearLayoutManager(this));
        vista.listaInventarios.setAdapter(adaptador);

        vista.btnCrearInventario.setOnClickListener(v -> pedirNombre(null));

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        salir();
                    }
                });

        observarModelo();
        modelo.cargarSiHaceFalta();
    }

    private void observarModelo() {
        modelo.inventarios().observe(this, this::mostrar);

        modelo.cargando().observe(this, cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            boolean vacia = adaptador.getItemCount() == 0;
            vista.progressInventarios.setVisibility(activo && vacia ? View.VISIBLE : View.GONE);
            vista.btnCrearInventario.setEnabled(!activo);
        });

        modelo.mensaje().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });

        modelo.activoCambiado().observe(this, evento -> {
            Integer id = evento != null ? evento.consumir() : null;
            if (id == null) return;
            huboCambio = true;
            adaptador.setActivo(id);
        });
    }

    private void mostrar(List<Inventario> inventarios) {
        adaptador.setActivo(modelo.activo());
        adaptador.submitList(inventarios, () -> adaptador.setActivo(modelo.activo()));
    }

    // ----------------------------------------------------------------- acciones

    @Override
    public void alElegir(@NonNull Inventario inventario) {
        if (inventario.getId() == modelo.activo()) {
            salir();
            return;
        }
        modelo.elegir(inventario);
        // Se sale enseguida: elegir inventario es lo que se venia a hacer.
        salir();
    }

    @Override
    public void alPedirOpciones(@NonNull Inventario inventario) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(inventario.getNombre())
                .setItems(new CharSequence[]{
                        getString(R.string.inventario_renombrar),
                        getString(R.string.inventario_eliminar)
                }, (dialogo, indice) -> {
                    if (indice == 0) {
                        pedirNombre(inventario);
                    } else {
                        confirmarBorrado(inventario);
                    }
                })
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    /** @param existente null para crear uno nuevo. */
    private void pedirNombre(Inventario existente) {
        EditText campo = new EditText(this);
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        campo.setHint(R.string.inventario_nombre_hint);
        if (existente != null) {
            campo.setText(existente.getNombre());
            campo.setSelectAllOnFocus(true);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existente == null
                        ? R.string.inventario_crear : R.string.inventario_renombrar)
                .setView(campo)
                .setPositiveButton(R.string.accion_guardar, (d, w) -> {
                    String nombre = campo.getText().toString().trim();
                    if (nombre.isEmpty()) {
                        Ui.aviso(vista.getRoot(),
                                getString(R.string.error_campo_requerido));
                        return;
                    }
                    if (existente == null) {
                        modelo.crear(nombre);
                    } else {
                        modelo.renombrar(existente, nombre);
                    }
                })
                .setNegativeButton(R.string.accion_cancelar, null)
                .show();
    }

    private void confirmarBorrado(Inventario inventario) {
        // El servidor rechaza borrar uno con productos; aqui se avisa antes para no
        // hacer un viaje que ya se sabe que va a fallar.
        if (!inventario.vacio()) {
            Ui.aviso(vista.getRoot(), getString(R.string.inventario_no_vacio));
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogo_confirmar)
                .setMessage(getString(R.string.inventario_confirmar_borrado,
                        inventario.getNombre()))
                .setPositiveButton(R.string.dialogo_si, (d, w) -> modelo.eliminar(inventario))
                .setNegativeButton(R.string.dialogo_no, null)
                .show();
    }

    private void salir() {
        Intent resultado = new Intent();
        resultado.putExtra(EXTRA_CAMBIO, huboCambio);
        setResult(Activity.RESULT_OK, resultado);
        finish();
    }
}
