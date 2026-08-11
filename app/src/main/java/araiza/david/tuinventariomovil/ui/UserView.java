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

    /**
     * Escanear lleva directamente a la ficha del producto.
     *
     * Antes filtraba el listado, lo que obligaba a tocar la fila resultante y luego
     * a borrar la busqueda a mano. Pero consultar un producto concreto es justo el
     * trabajo de este rol, y en la ficha es donde estan el precio y las existencias
     * a tamano legible. El administrador conserva su comportamiento, que es abrir
     * el ajuste rapido de stock.
     */
    @Override
    protected void alLeerCodigo(@NonNull String codigo) {
        Producto encontrado = modelo.buscarPorCodigo(codigo);
        if (encontrado != null) {
            abrirFicha(encontrado);
        } else {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_escaneo_no_encontrado));
        }
    }
}
