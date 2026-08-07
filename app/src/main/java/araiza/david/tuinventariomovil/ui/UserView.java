package araiza.david.tuinventariomovil.ui;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.ui.adapter.ProductoAdapter;
import araiza.david.tuinventariomovil.util.Ui;

/** Inventario en modo consulta: buscar y escanear, sin acciones de edicion. */
public class UserView extends ListadoActivity {

    @Override
    protected int tituloPantalla() {
        return R.string.titulo_usuario;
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
        return ProductoAdapter.Modo.LECTURA;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;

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
            filtrarPorCodigo(codigo);
        } else {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_escaneo_no_encontrado));
        }
    }
}
