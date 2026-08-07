package araiza.david.tuinventariomovil.ui.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.ItemProductoBinding;
import araiza.david.tuinventariomovil.util.Imagenes;
import araiza.david.tuinventariomovil.util.Ui;

/**
 * Listado de productos.
 *
 * Usa {@link ListAdapter}, que calcula el diff en un hilo de fondo; la version
 * anterior lo hacia en el hilo principal en cada refresco.
 */
public class ProductoAdapter extends ListAdapter<Producto, ProductoAdapter.ProductoViewHolder> {

    /** Que acciones ofrece cada fila. */
    public enum Modo {
        /** Solo consulta. */
        LECTURA,
        /** Editar y mover a papelera. */
        ADMIN,
        /** Restaurar y eliminar definitivamente. */
        PAPELERA
    }

    public interface Acciones {
        /** Toque en la fila: abre la ficha del producto. */
        void alTocar(Producto producto);

        void alEditar(Producto producto);

        void alRestaurar(Producto producto);

        void alEliminar(Producto producto);
    }

    private static final DiffUtil.ItemCallback<Producto> DIFF =
            new DiffUtil.ItemCallback<Producto>() {
                @Override
                public boolean areItemsTheSame(@NonNull Producto viejo, @NonNull Producto nuevo) {
                    return viejo.getId() != null && viejo.getId().equals(nuevo.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Producto viejo,
                                                  @NonNull Producto nuevo) {
                    return viejo.equals(nuevo);
                }
            };

    private final Modo modo;
    private final Acciones acciones;

    /** En cuadricula la fila se reduce: cabe menos texto por celda. */
    private boolean compacto;

    public ProductoAdapter(@NonNull Modo modo, @NonNull Acciones acciones) {
        super(DIFF);
        this.modo = modo;
        this.acciones = acciones;
        setHasStableIds(true);
    }

    /** Cambia entre fila de lista y celda de cuadricula. */
    public void setCompacto(boolean compacto) {
        this.compacto = compacto;
    }

    @Override
    public long getItemId(int posicion) {
        Integer id = getItem(posicion).getId();
        return id != null ? id : RecyclerView.NO_ID;
    }

    private static final int TIPO_LISTA = 0;
    private static final int TIPO_CUADRICULA = 1;

    @Override
    public int getItemViewType(int posicion) {
        return compacto ? TIPO_CUADRICULA : TIPO_LISTA;
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        int layout = tipo == TIPO_CUADRICULA
                ? R.layout.item_producto_grid
                : R.layout.item_producto;
        // Los dos layouts declaran los mismos identificadores, asi que comparten
        // la clase de binding generada.
        View raiz = LayoutInflater.from(padre.getContext()).inflate(layout, padre, false);
        return new ProductoViewHolder(ItemProductoBinding.bind(raiz));
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int posicion) {
        holder.enlazar(getItem(posicion));
    }

    @Override
    public void onViewRecycled(@NonNull ProductoViewHolder holder) {
        super.onViewRecycled(holder);
        holder.liberarImagen();
    }

    public class ProductoViewHolder extends RecyclerView.ViewHolder {

        private final ItemProductoBinding vista;

        ProductoViewHolder(ItemProductoBinding vista) {
            super(vista.getRoot());
            this.vista = vista;

            vista.btnPrimario.setOnClickListener(v -> {
                Producto p = productoActual();
                if (p == null) return;
                if (modo == Modo.PAPELERA) {
                    acciones.alRestaurar(p);
                } else {
                    acciones.alEditar(p);
                }
            });

            vista.btnSecundario.setOnClickListener(v -> {
                Producto p = productoActual();
                if (p != null) acciones.alEliminar(p);
            });

            vista.getRoot().setOnClickListener(v -> {
                Producto p = productoActual();
                if (p != null) acciones.alTocar(p);
            });
        }

        void enlazar(Producto producto) {
            vista.tvNombreProducto.setText(producto.getNombre());
            vista.tvPrecioProducto.setText(Ui.moneda(producto.getPrecio()));
            vista.tvCodigoProducto.setText(
                    vista.getRoot().getContext().getString(R.string.formato_codigo,
                            producto.getCodigo().isEmpty() ? "—" : producto.getCodigo()));

            String descripcion = producto.getDescripcion();
            vista.tvDescripcionProducto.setText(descripcion);
            if (!compacto) {
                vista.tvDescripcionProducto.setVisibility(
                        descripcion.isEmpty() ? View.GONE : View.VISIBLE);
            }

            pintarStock(producto.getStock());
            cargarImagen(producto);
            configurarBotones();
            describirParaLectorDePantalla(producto);
        }

        /**
         * TalkBack leia la fila trozo a trozo ("Tornillo", "15,00", "Cod: 123",
         * "Stock: 4"), obligando a recomponer la frase mentalmente. Con una
         * descripcion en la raiz y los hijos marcados como no importantes, la fila
         * se anuncia de una vez y como una frase.
         */
        private void describirParaLectorDePantalla(Producto producto) {
            var contexto = vista.getRoot().getContext();
            String codigo = producto.getCodigo().isEmpty()
                    ? contexto.getString(R.string.sin_codigo)
                    : producto.getCodigo();

            vista.getRoot().setContentDescription(contexto.getString(
                    R.string.desc_fila_producto,
                    producto.getNombre(),
                    Ui.moneda(producto.getPrecio()),
                    contexto.getResources().getQuantityString(
                            R.plurals.conteo_unidades, producto.getStock(), producto.getStock()),
                    codigo));

            vista.tvNombreProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            vista.tvPrecioProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            vista.tvCodigoProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            vista.tvStockProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            vista.tvDescripcionProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            vista.imgProducto.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        /** El stock se colorea para que un desabasto salte a la vista. */
        private void pintarStock(int stock) {
            vista.tvStockProducto.setText(
                    vista.getRoot().getContext().getString(R.string.formato_stock, stock));

            int fondo;
            if (stock <= 0) {
                fondo = R.color.stock_agotado;
            } else if (stock <= Preferencias.obtener().umbralStockBajo()) {
                // El umbral sale de los ajustes. Antes estaba fijo en 5, asi que
                // cambiarlo pintaba de naranja la ficha pero no la fila del listado.
                fondo = R.color.stock_bajo;
            } else {
                fondo = R.color.stock_ok;
            }
            // El tint va en la vista, no en el drawable: los Drawable de recursos
            // comparten ConstantState y tintar uno repintaria todos los reciclados.
            vista.tvStockProducto.setBackgroundTintList(ColorStateList.valueOf(
                    vista.getRoot().getContext().getColor(fondo)));
        }

        private void cargarImagen(Producto producto) {
            if (!producto.tieneImagen()) {
                Glide.with(vista.imgProducto).clear(vista.imgProducto);
                vista.imgProducto.setImageResource(R.drawable.ic_producto_sin_imagen);
                return;
            }
            // DATA guarda en disco el JPEG tal cual llego, no el bitmap ya recortado:
            // ocupa bastante menos y sirve igual para la ficha, que lo pinta entero.
            // Es ademas lo que permite ver las fotos sin conexion.
            Glide.with(vista.imgProducto)
                    .load(Imagenes.url(producto))
                    .signature(Imagenes.firma(producto))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .placeholder(R.drawable.ic_producto_sin_imagen)
                    .error(R.drawable.ic_producto_sin_imagen)
                    .centerCrop()
                    .into(vista.imgProducto);
        }

        private void configurarBotones() {
            if (modo == Modo.LECTURA) {
                vista.grupoAcciones.setVisibility(View.GONE);
                return;
            }
            vista.grupoAcciones.setVisibility(View.VISIBLE);

            boolean papelera = modo == Modo.PAPELERA;
            vista.btnPrimario.setText(papelera ? R.string.accion_restaurar : R.string.accion_editar);
            vista.btnSecundario.setText(papelera ? R.string.accion_borrar : R.string.accion_eliminar);

            // Restaurar es una accion constructiva y editar una de cambio: el color
            // lo distingue sin tener que leer el texto del boton.
            vista.btnPrimario.setBackgroundTintList(ColorStateList.valueOf(
                    vista.getRoot().getContext().getColor(
                            papelera ? R.color.accion_restaurar : R.color.accion_editar)));
        }

        void liberarImagen() {
            Glide.with(vista.imgProducto).clear(vista.imgProducto);
        }

        private Producto productoActual() {
            int posicion = getBindingAdapterPosition();
            return posicion != RecyclerView.NO_POSITION ? getItem(posicion) : null;
        }
    }
}
