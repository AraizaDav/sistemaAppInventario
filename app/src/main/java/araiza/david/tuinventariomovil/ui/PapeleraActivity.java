package araiza.david.tuinventariomovil.ui;

import androidx.annotation.NonNull;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.ui.adapter.ProductoAdapter;
import araiza.david.tuinventariomovil.util.Ui;

/** Productos enviados a la papelera: se pueden restaurar o borrar para siempre. */
public class PapeleraActivity extends ListadoActivity {

    @Override
    protected int tituloPantalla() {
        return R.string.titulo_papelera;
    }

    @Override
    protected int hintBusqueda() {
        return R.string.hint_buscar_papelera;
    }

    @Override
    protected int mensajeVacio() {
        return R.string.vacio_papelera;
    }

    @Override
    protected ProductoAdapter.Modo modoAdaptador() {
        return ProductoAdapter.Modo.PAPELERA;
    }

    @Override
    protected boolean esPapelera() {
        return true;
    }

    @Override
    protected boolean mostrarFlechaAtras() {
        return true;
    }

    @Override
    protected boolean mostrarAjustes() {
        // Se sale con la flecha; los ajustes viven en las pantallas principales.
        return false;
    }

    @Override
    protected boolean mostrarResumen() {
        // Las cifras describen el inventario activo, no lo que esta descartado.
        return false;
    }

    @Override
    protected void alLeerCodigo(@NonNull String codigo) {
        if (modelo.buscarPorCodigo(codigo) != null) {
            filtrarPorCodigo(codigo);
        } else {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_escaneo_no_en_papelera));
        }
    }

    @Override
    public void alRestaurar(Producto producto) {
        modelo.restaurar(producto);
    }

    @Override
    public void alEliminar(Producto producto) {
        confirmar(R.string.dialogo_confirmar, R.string.dialogo_borrar_msg,
                R.string.accion_borrar, () -> modelo.eliminarDefinitivamente(producto));
    }
}
