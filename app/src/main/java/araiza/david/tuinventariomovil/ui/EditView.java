package araiza.david.tuinventariomovil.ui;

import android.os.Bundle;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.util.Ui;

/** Edicion de un producto existente. */
public class EditView extends FormProductoActivity {

    public static final String EXTRA_ID = "ID_ENVIADO";

    private Integer idProducto;

    /** Copia de los datos tal como se cargaron, para detectar cambios sin guardar. */
    @Nullable
    private Producto original;

    @Override
    protected int tituloPantalla() {
        return R.string.titulo_editar_producto;
    }

    @Override
    protected int textoBotonGuardar() {
        return R.string.accion_actualizar;
    }

    @Override
    protected int textoBotonSecundario() {
        return R.string.accion_eliminar;
    }

    @Override
    protected boolean codigoEditable() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int recibido = getIntent().getIntExtra(EXTRA_ID, -1);
        if (recibido <= 0) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_producto_no_encontrado));
            finish();
            return;
        }
        idProducto = recibido;

        modelo.producto().observe(this, this::mostrarProducto);
        modelo.cargarProducto(idProducto);
    }

    private void mostrarProducto(@Nullable Producto producto) {
        if (producto == null) return;

        original = producto;

        vista.txtNombre.setText(producto.getNombre());
        vista.txtPrecio.setText(String.format(Locale.US, "%.2f", producto.getPrecio()));
        vista.txtStock.setText(String.valueOf(producto.getStock()));
        vista.txtDescripcion.setText(producto.getDescripcion());
        vista.txtCodeBarras.setText(producto.getCodigo());
    }

    @Override
    protected void alPulsarGuardar(String nombre, double precio, int stock,
                                   String descripcion, String codigo) {
        if (idProducto == null) return;
        // Sin enPapelera: editar un producto ya no puede sacarlo ni meterlo en la
        // papelera por accidente, para eso estan sus acciones propias.
        modelo.actualizar(idProducto, nombre, precio, stock, descripcion, codigo);
    }

    @Override
    protected void alPulsarSecundario() {
        if (idProducto == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogo_confirmar)
                .setMessage(R.string.dialogo_papelera_msg)
                .setPositiveButton(R.string.dialogo_si, (d, w) -> modelo.moverAPapelera(idProducto))
                .setNegativeButton(R.string.dialogo_no, null)
                .show();
    }

    @Override
    protected boolean hayCambiosSinGuardar() {
        if (original == null) return false;

        boolean mismoTexto = Ui.texto(vista.txtNombre).equals(original.getNombre())
                && Ui.texto(vista.txtDescripcion).equals(original.getDescripcion());
        boolean mismoPrecio = Ui.texto(vista.txtPrecio)
                .equals(String.format(Locale.US, "%.2f", original.getPrecio()));
        boolean mismoStock = Ui.texto(vista.txtStock)
                .equals(String.valueOf(original.getStock()));
        return !(mismoTexto && mismoPrecio && mismoStock) || modelo.imagenModificada();
    }
}
