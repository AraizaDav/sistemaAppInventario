package araiza.david.tuinventariomovil.ui;

import android.os.Bundle;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.util.Ui;

/** Alta de un producto nuevo. */
public class FormCrearProducto extends FormProductoActivity {

    /** Codigo leido en la pantalla anterior, si el producto se creo tras un escaneo. */
    public static final String EXTRA_CODIGO = "CODIGO_ESCANEADO";

    @Override
    protected int tituloPantalla() {
        return R.string.titulo_crear_producto;
    }

    @Override
    protected int textoBotonGuardar() {
        return R.string.accion_crear;
    }

    @Override
    protected int textoBotonSecundario() {
        return R.string.accion_cancelar;
    }

    @Override
    protected boolean codigoEditable() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState == null) {
            String codigo = getIntent().getStringExtra(EXTRA_CODIGO);
            if (codigo != null && !codigo.isEmpty()) {
                escribirCodigo(codigo);
                vista.txtNombre.requestFocus();
            }
        }
    }

    @Override
    protected void alPulsarGuardar(String nombre, double precio, int stock,
                                   String descripcion, String codigo) {
        modelo.crear(nombre, precio, stock, descripcion, codigo);
    }

    @Override
    protected void alPulsarSecundario() {
        salirConfirmando();
    }

    @Override
    protected boolean hayCambiosSinGuardar() {
        return !Ui.texto(vista.txtNombre).isEmpty()
                || !Ui.texto(vista.txtPrecio).isEmpty()
                || !Ui.texto(vista.txtStock).isEmpty()
                || !Ui.texto(vista.txtDescripcion).isEmpty()
                || !Ui.texto(vista.txtCodeBarras).isEmpty()
                || modelo.hayImagen();
    }
}
