package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.ui.adapter.ProductoAdapter;
import araiza.david.tuinventariomovil.util.Ui;

/** Inventario con permisos de administracion: crear, editar y enviar a papelera. */
public class AdminView extends ListadoActivity {

    @Override
    protected int tituloPantalla() {
        return R.string.titulo_administrador;
    }

    @Override
    protected int hintBusqueda() {
        return R.string.hint_buscar;
    }

    @Override
    protected int mensajeVacio() {
        return R.string.vacio_inventario;
    }

    @Override
    protected ProductoAdapter.Modo modoAdaptador() {
        return ProductoAdapter.Modo.ADMIN;
    }

    @Override
    protected boolean mostrarBotonAgregar() {
        return true;
    }

    @Override
    protected boolean mostrarOpcionPapelera() {
        return true;
    }

    @Override
    protected boolean permitirExportar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;

        vista.btnAgregarProducto.setOnClickListener(v ->
                startActivity(new Intent(this, FormCrearProducto.class)));

        // Atras en la pantalla principal manda la app al fondo en vez de volver
        // al login, que ya no esta en la pila.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }

    @Override
    protected void alLeerCodigo(@NonNull String codigo) {
        Producto encontrado = modelo.buscarPorCodigo(codigo);
        if (encontrado != null) {
            abrirEdicion(encontrado);
        } else {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_escaneo_crear));
            Intent intent = new Intent(this, FormCrearProducto.class);
            intent.putExtra(FormCrearProducto.EXTRA_CODIGO, codigo);
            startActivity(intent);
        }
    }

    @Override
    public void alEditar(Producto producto) {
        abrirEdicion(producto);
    }

    @Override
    public void alEliminar(Producto producto) {
        confirmar(R.string.dialogo_confirmar, R.string.dialogo_papelera_msg,
                R.string.dialogo_si, () -> modelo.moverAPapelera(producto));
    }

    private void abrirEdicion(Producto producto) {
        Intent intent = new Intent(this, EditView.class);
        intent.putExtra(EditView.EXTRA_ID, producto.getId());
        startActivity(intent);
    }
}
