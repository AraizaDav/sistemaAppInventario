package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

        // El producto llega ya releido del servidor, para no ajustar sobre una cifra
        // desfasada.
        modelo.ajusteRapido().observe(this, evento -> {
            Producto producto = evento != null ? evento.consumir() : null;
            if (producto != null) abrirAjusteRapido(producto);
        });

        // Atras en la pantalla principal manda la app al fondo en vez de volver
        // al login, que ya no esta en la pila.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }

    /**
     * Escanear un producto conocido abre el ajuste rapido de existencias.
     *
     * Antes llevaba al formulario completo, que es donde se cambian nombre, precio
     * o foto; pero lo que se hace escaner en mano es dar entrada o salida, y para
     * eso el formulario entero sobra. Desde el propio dialogo se puede saltar a la
     * ficha si de verdad hay que editar algo mas.
     */
    @Override
    protected void alLeerCodigo(@NonNull String codigo) {
        Producto encontrado = modelo.buscarPorCodigo(codigo);
        if (encontrado != null) {
            modelo.prepararAjusteRapido(encontrado);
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

    private void abrirAjusteRapido(Producto producto) {
        AjusteStockDialog.mostrar(this, producto, new AjusteStockDialog.Acciones() {
            @Override
            public void alGuardar(@NonNull Producto objetivo, int nuevoStock,
                                  @Nullable String nota) {
                modelo.ajustarStock(objetivo, nuevoStock, nota);
            }

            @Override
            public void alAbrirFicha(@NonNull Producto objetivo) {
                alTocar(objetivo);
            }
        });
    }

    private void abrirEdicion(Producto producto) {
        Intent intent = new Intent(this, EditView.class);
        intent.putExtra(EditView.EXTRA_ID, producto.getId());
        startActivity(intent);
    }
}
