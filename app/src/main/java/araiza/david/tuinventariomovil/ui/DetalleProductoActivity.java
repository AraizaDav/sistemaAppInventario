package araiza.david.tuinventariomovil.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.snackbar.Snackbar;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.ActivityDetalleProductoBinding;
import araiza.david.tuinventariomovil.util.AppExecutors;
import araiza.david.tuinventariomovil.util.CodigoBarras;
import araiza.david.tuinventariomovil.util.Imagenes;
import araiza.david.tuinventariomovil.util.TarjetaCompartir;
import araiza.david.tuinventariomovil.util.Ui;

/**
 * Ficha completa de un producto: imagen ampliada, codigo de barras imprimible y
 * ajuste rapido de existencias sin pasar por el formulario de edicion.
 */
public class DetalleProductoActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "ID_PRODUCTO";

    private ActivityDetalleProductoBinding vista;
    private DetalleProductoViewModel modelo;
    private boolean esAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        vista = ActivityDetalleProductoBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Ui.aplicarInsetsDeSistema(vista.getRoot());

        int id = getIntent().getIntExtra(EXTRA_ID, -1);
        if (id <= 0) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_producto_no_encontrado));
            finish();
            return;
        }

        esAdmin = new SessionManager(this).rol().esAdmin();

        setSupportActionBar(vista.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        vista.toolbar.setNavigationOnClickListener(v -> finish());

        modelo = new ViewModelProvider(this).get(DetalleProductoViewModel.class);

        prepararAcciones(id);
        observarModelo();

        modelo.cargar(id);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Al volver de la edicion los datos pueden haber cambiado.
        modelo.recargar();
        // Y mientras la ficha este abierta se vigila este producto en el servidor.
        modelo.iniciarSincronizacion();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (modelo != null) modelo.detenerSincronizacion();
    }

    private void prepararAcciones(int id) {
        // La ficha es de consulta: los cambios se hacen en el formulario de edicion.
        vista.btnEditar.setVisibility(esAdmin ? View.VISIBLE : View.GONE);
        vista.btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditView.class);
            intent.putExtra(EditView.EXTRA_ID, id);
            startActivity(intent);
        });

        vista.btnCompartir.setOnClickListener(v -> compartirFicha());
    }

    private void observarModelo() {
        modelo.producto().observe(this, this::mostrar);

        modelo.ocupado().observe(this, ocupado ->
                vista.progressBar.setVisibility(
                        Boolean.TRUE.equals(ocupado) ? View.VISIBLE : View.GONE));

        modelo.mensaje().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) Ui.aviso(vista.getRoot(), texto);
        });

        modelo.cerrar().observe(this, evento -> {
            Boolean cerrar = evento != null ? evento.consumir() : null;
            if (cerrar != null) finish();
        });

        modelo.cambioRemoto().observe(this, evento -> {
            String texto = evento != null ? evento.consumir() : null;
            if (texto != null) {
                // La ficha ya se repinto sola; el aviso explica por que.
                Snackbar.make(vista.getRoot(), texto, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void mostrar(@Nullable Producto producto) {
        if (producto == null) return;

        vista.tvNombre.setText(producto.getNombre());
        vista.tvPrecio.setText(Ui.moneda(producto.getPrecio()));
        vista.tvStock.setText(String.valueOf(producto.getStock()));

        // Cuanto vale lo que hay en almacen de este producto.
        int unidades = Math.max(0, producto.getStock());
        vista.tvValorTotal.setText(getString(R.string.formato_valor_total,
                Ui.moneda(producto.getPrecio() * unidades)));

        String descripcion = producto.getDescripcion();
        vista.tvDescripcion.setText(descripcion);
        vista.tvDescripcion.setVisibility(descripcion.isEmpty() ? View.GONE : View.VISIBLE);

        vista.tvCodigo.setText(producto.getCodigo().isEmpty()
                ? getString(R.string.sin_codigo) : producto.getCodigo());

        mostrarAvisoDeStock(producto.getStock());
        mostrarImagen(producto);
        mostrarCodigoDeBarras(producto.getCodigo());
    }

    private void mostrarAvisoDeStock(int stock) {
        int umbral = Preferencias.obtener().umbralStockBajo();

        if (stock <= 0) {
            vista.tvAvisoStock.setVisibility(View.VISIBLE);
            vista.tvAvisoStock.setText(R.string.aviso_agotado);
            vista.tvAvisoStock.setTextColor(getColor(R.color.stock_agotado));
        } else if (stock <= umbral) {
            vista.tvAvisoStock.setVisibility(View.VISIBLE);
            vista.tvAvisoStock.setText(getResources().getQuantityString(
                    R.plurals.aviso_stock_bajo, umbral, umbral));
            vista.tvAvisoStock.setTextColor(getColor(R.color.stock_bajo));
        } else {
            vista.tvAvisoStock.setVisibility(View.GONE);
        }
    }

    private void mostrarImagen(Producto producto) {
        if (!producto.tieneImagen()) {
            Glide.with(this).clear(vista.imgProducto);
            vista.imgProducto.setImageResource(R.drawable.ic_producto_sin_imagen);
            return;
        }
        // fitCenter y no centerCrop: en la ficha interesa ver el producto completo,
        // aunque queden margenes; recortarlo escondia parte de la foto.
        Glide.with(this)
                .load(Imagenes.url(producto))
                .signature(Imagenes.firma(producto))
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .placeholder(R.drawable.ic_producto_sin_imagen)
                .error(R.drawable.ic_producto_sin_imagen)
                .fitCenter()
                .into(vista.imgProducto);
    }

    private void mostrarCodigoDeBarras(String codigo) {
        if (codigo.isEmpty()) {
            vista.imgCodigoBarras.setVisibility(View.GONE);
            return;
        }
        // Generar la matriz y el bitmap lleva unos milisegundos; fuera del hilo
        // principal para no retrasar la aparicion de la pantalla.
        AppExecutors.enSegundoPlano(() -> {
            Bitmap imagen = CodigoBarras.generar(codigo, 900, 300);
            AppExecutors.enHiloPrincipal(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (imagen == null) {
                    vista.imgCodigoBarras.setVisibility(View.GONE);
                } else {
                    vista.imgCodigoBarras.setVisibility(View.VISIBLE);
                    vista.imgCodigoBarras.setImageBitmap(imagen);
                }
            });
        });
    }

    private void compartirFicha() {
        Producto producto = modelo.producto().getValue();
        if (producto == null) return;

        vista.btnCompartir.setEnabled(false);
        Ui.aviso(vista.getRoot(), getString(R.string.msg_generando_tarjeta));

        TarjetaCompartir.generarAsync(this, producto, (imagen, error) -> {
            vista.btnCompartir.setEnabled(true);

            if (imagen == null) {
                Ui.aviso(vista.getRoot(), getString(R.string.msg_compartir_error));
                return;
            }

            Intent envio = TarjetaCompartir.intentDeCompartir(this, imagen, producto);
            startActivity(Intent.createChooser(envio, getString(R.string.accion_compartir)));
        });
    }
}
