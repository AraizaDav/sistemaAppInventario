package araiza.david.tuinventariomovil.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import java.util.List;

import androidx.activity.EdgeToEdge;
import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.snackbar.Snackbar;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.SessionManager;
import araiza.david.tuinventariomovil.data.model.MovimientoStock;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.ActivityDetalleProductoBinding;
import araiza.david.tuinventariomovil.databinding.ItemMovimientoBinding;
import araiza.david.tuinventariomovil.util.AppExecutors;
import araiza.david.tuinventariomovil.util.CodigoBarras;
import araiza.david.tuinventariomovil.util.Fechas;
import araiza.david.tuinventariomovil.util.Imagenes;
import araiza.david.tuinventariomovil.util.TarjetaCompartir;
import araiza.david.tuinventariomovil.util.Unidades;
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
        vista.barraEditar.setVisibility(esAdmin ? View.VISIBLE : View.GONE);
        vista.btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditView.class);
            intent.putExtra(EditView.EXTRA_ID, id);
            startActivity(intent);
        });

        vista.btnCompartir.setOnClickListener(v -> compartirFicha());

        // Mantener pulsado el codigo lo copia: normalmente hace falta para pegarlo
        // en un pedido o en un buscador, y transcribirlo a mano invita a errarlo.
        vista.tvCodigo.setOnLongClickListener(v -> copiarCodigo());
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

        modelo.movimientos().observe(this, this::pintarHistorial);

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
        // La etiqueta "Existencias" no dice en que se miden; la unidad si.
        vista.tvUnidad.setText(Unidades.cantidad(this, producto.getStock(),
                producto.unidadMedida()));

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
            pintarPastilla(vista.tvAvisoStock,
                    R.color.estado_agotado, R.color.estado_agotado_suave);
        } else if (stock <= umbral) {
            vista.tvAvisoStock.setVisibility(View.VISIBLE);
            vista.tvAvisoStock.setText(getResources().getQuantityString(
                    R.plurals.aviso_stock_bajo, umbral, umbral));
            pintarPastilla(vista.tvAvisoStock, R.color.estado_bajo, R.color.estado_bajo_suave);
        } else {
            vista.tvAvisoStock.setVisibility(View.GONE);
        }
    }

    /**
     * Da color a una pastilla de estado: fondo suave y letra del tono fuerte.
     *
     * El tinte se aplica sobre la vista y no sobre el drawable porque los recursos
     * comparten ConstantState y tenir uno repintaria todos los demas.
     */
    private void pintarPastilla(TextView pastilla, @ColorRes int tinta, @ColorRes int fondo) {
        pastilla.setTextColor(getColor(tinta));
        pastilla.setBackgroundTintList(ColorStateList.valueOf(getColor(fondo)));
    }

    private void mostrarImagen(Producto producto) {
        if (!producto.tieneImagen()) {
            Glide.with(this).clear(vista.imgProducto);
            vista.imgProducto.setImageResource(R.drawable.img_sin_foto);
            return;
        }
        // fitCenter y no centerCrop: en la ficha interesa ver el producto completo,
        // aunque queden margenes; recortarlo escondia parte de la foto.
        Glide.with(this)
                .load(Imagenes.url(producto))
                .signature(Imagenes.firma(producto))
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .placeholder(R.drawable.img_sin_foto)
                .error(R.drawable.img_sin_foto)
                .fitCenter()
                .into(vista.imgProducto);
    }

    /**
     * Pinta las ultimas lineas del historial.
     *
     * Se inflan a mano en un LinearLayout en vez de montar un RecyclerView: son
     * quince como mucho, y una lista con su propio scroll dentro del scroll de la
     * ficha da mas problemas de los que resuelve.
     */
    private void pintarHistorial(@Nullable List<MovimientoStock> movimientos) {
        vista.contenedorHistorial.removeAllViews();

        if (movimientos == null || movimientos.isEmpty()) {
            vista.tarjetaHistorial.setVisibility(View.GONE);
            return;
        }
        vista.tarjetaHistorial.setVisibility(View.VISIBLE);

        LayoutInflater inflador = getLayoutInflater();
        for (MovimientoStock movimiento : movimientos) {
            ItemMovimientoBinding linea =
                    ItemMovimientoBinding.inflate(inflador, vista.contenedorHistorial, false);
            rellenarMovimiento(linea, movimiento);
            vista.contenedorHistorial.addView(linea.getRoot());
        }
    }

    private void rellenarMovimiento(ItemMovimientoBinding linea, MovimientoStock movimiento) {
        int diferencia = movimiento.diferencia();

        linea.tvVariacion.setText(getString(diferencia >= 0
                ? R.string.historial_variacion_mas
                : R.string.historial_variacion_menos, diferencia));
        // Verde lo que entra, rojo lo que sale: se lee de un vistazo sin leer cifras.
        pintarPastilla(linea.tvVariacion,
                diferencia >= 0 ? R.color.estado_ok : R.color.estado_agotado,
                diferencia >= 0 ? R.color.estado_ok_suave : R.color.estado_agotado_suave);

        linea.tvDescripcionMovimiento.setText(movimiento.esAlta()
                ? getString(R.string.historial_alta, movimiento.getStockNuevo())
                : getString(R.string.historial_cambio,
                movimiento.getStockAnterior(), movimiento.getStockNuevo()));

        linea.tvDetalleMovimiento.setText(detalleDeMovimiento(movimiento));
    }

    /** Fecha, autor y motivo, saltando lo que venga vacio. */
    private String detalleDeMovimiento(MovimientoStock movimiento) {
        StringBuilder detalle = new StringBuilder(Fechas.legible(movimiento.getFecha()));
        if (!movimiento.getUsuario().isEmpty()) {
            detalle.append(" · ").append(movimiento.getUsuario());
        }
        if (!movimiento.getNota().isEmpty() && !movimiento.esAlta()) {
            detalle.append(" · ").append(movimiento.getNota());
        }
        return detalle.toString();
    }

    /** @return false si no habia codigo que copiar, para no consumir el gesto. */
    private boolean copiarCodigo() {
        Producto actual = modelo.producto().getValue();
        String codigo = actual != null ? actual.getCodigo() : "";
        if (codigo.isEmpty()) return false;

        ClipboardManager portapapeles = getSystemService(ClipboardManager.class);
        if (portapapeles == null) return false;

        portapapeles.setPrimaryClip(
                ClipData.newPlainText(getString(R.string.etiqueta_codigo), codigo));

        // Desde Android 13 el sistema muestra su propio aviso al copiar; repetirlo
        // saldria duplicado en pantalla.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Ui.aviso(vista.getRoot(), getString(R.string.msg_codigo_copiado));
        }
        return true;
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
