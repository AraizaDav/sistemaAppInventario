package araiza.david.tuinventariomovil.ui.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import java.util.Collections;
import java.util.Set;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.ItemProductoBinding;
import araiza.david.tuinventariomovil.util.Imagenes;
import araiza.david.tuinventariomovil.util.Unidades;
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
        /** Toque en la fila: abre la ficha del producto, o marca si hay seleccion. */
        void alTocar(Producto producto);

        /** Pulsacion larga: arranca el modo de seleccion multiple. */
        void alMantenerPulsado(Producto producto);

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

    /** Ids marcados. Se guarda la referencia que publica el ViewModel. */
    private Set<Integer> seleccion = Collections.emptySet();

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

    /**
     * Actualiza que productos estan marcados.
     *
     * Solo se repintan las filas cuyo estado cambio, no la lista entera: al marcar
     * el vigesimo producto no tiene sentido rehacer los diecinueve anteriores.
     */
    public void setSeleccion(@NonNull Set<Integer> nueva) {
        Set<Integer> anterior = seleccion;
        seleccion = nueva;

        for (int i = 0; i < getItemCount(); i++) {
            Integer id = getItem(i).getId();
            if (id == null) continue;
            if (anterior.contains(id) != nueva.contains(id)) {
                notifyItemChanged(i);
            }
        }
    }

    public boolean enModoSeleccion() {
        return !seleccion.isEmpty();
    }

    @Override
    public long getItemId(int posicion) {
        Integer id = getItem(posicion).getId();
        return id != null ? id : RecyclerView.NO_ID;
    }

    /** Grosor del borde de una tarjeta marcada, en pixeles. */
    private static final int GROSOR_BORDE_SELECCION = 6;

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

            vista.getRoot().setOnLongClickListener(v -> {
                Producto p = productoActual();
                if (p == null) return false;
                acciones.alMantenerPulsado(p);
                return true;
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

            pintarStock(producto);
            cargarImagen(producto);
            configurarBotones();
            pintarSeleccion(producto);
            describirParaLectorDePantalla(producto);
        }

        /**
         * Marca visualmente la fila seleccionada.
         *
         * Mientras hay seleccion activa se ocultan los botones de la fila: pulsar
         * "Editar" en medio de una seleccion multiple es una fuente segura de
         * errores, y el toque debe servir solo para marcar y desmarcar.
         */
        private void pintarSeleccion(Producto producto) {
            boolean marcado = producto.getId() != null
                    && seleccion.contains(producto.getId());

            vista.iconoSeleccion.setVisibility(marcado ? View.VISIBLE : View.GONE);

            // Ademas del velo sobre la foto, la tarjeta se bordea: en cuadricula la
            // foto es pequena y el borde es lo que hace evidente que esta marcada.
            var tarjeta = vista.getRoot();
            tarjeta.setStrokeWidth(marcado ? GROSOR_BORDE_SELECCION : 0);
            tarjeta.setStrokeColor(tarjeta.getContext().getColor(R.color.marca));

            if (enModoSeleccion()) {
                vista.grupoAcciones.setVisibility(View.GONE);
            }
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

            String descripcion = contexto.getString(
                    R.string.desc_fila_producto,
                    producto.getNombre(),
                    Ui.moneda(producto.getPrecio()),
                    contexto.getResources().getQuantityString(
                            R.plurals.conteo_unidades, producto.getStock(), producto.getStock()),
                    codigo);

            // Sin esto, en modo seleccion TalkBack lee la fila igual este marcada o
            // no, y no hay forma de saber que se lleva seleccionado.
            if (producto.getId() != null && seleccion.contains(producto.getId())) {
                descripcion = contexto.getString(R.string.desc_fila_seleccionada, descripcion);
            }
            vista.getRoot().setContentDescription(descripcion);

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
        private void pintarStock(Producto producto) {
            int stock = producto.getStock();
            var contexto = vista.getRoot().getContext();

            // Con la unidad delante: "8 cajas" dice mucho mas que "8", sobre todo en
            // un inventario donde conviven piezas sueltas, cajas y metros de cable.
            vista.tvStockProducto.setText(
                    Unidades.cantidad(contexto, stock, producto.unidadMedida()));

            // La pastilla es un fondo suave con la letra en el tono fuerte del
            // mismo estado. Con el fondo saturado que se usaba antes, una lista con
            // varios agotados se volvia un semaforo dificil de leer.
            int tinta;
            int fondo;
            if (stock <= 0) {
                tinta = R.color.estado_agotado;
                fondo = R.color.estado_agotado_suave;
            } else if (stock <= Preferencias.obtener().umbralStockBajo()) {
                // El umbral sale de los ajustes. Antes estaba fijo en 5, asi que
                // cambiarlo pintaba de naranja la ficha pero no la fila del listado.
                tinta = R.color.estado_bajo;
                fondo = R.color.estado_bajo_suave;
            } else {
                tinta = R.color.estado_ok;
                fondo = R.color.estado_ok_suave;
            }
            // El tint va en la vista, no en el drawable: los Drawable de recursos
            // comparten ConstantState y tintar uno repintaria todos los reciclados.
            vista.tvStockProducto.setBackgroundTintList(
                    ColorStateList.valueOf(contexto.getColor(fondo)));
            vista.tvStockProducto.setTextColor(contexto.getColor(tinta));
        }

        private void cargarImagen(Producto producto) {
            if (!producto.tieneImagen()) {
                Glide.with(vista.imgProducto).clear(vista.imgProducto);
                vista.imgProducto.setImageResource(R.drawable.img_sin_foto);
                return;
            }
            // DATA guarda en disco el JPEG tal cual llego, no el bitmap ya recortado:
            // ocupa bastante menos y sirve igual para la ficha, que lo pinta entero.
            // Es ademas lo que permite ver las fotos sin conexion.
            Glide.with(vista.imgProducto)
                    .load(Imagenes.url(producto))
                    .signature(Imagenes.firma(producto))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .placeholder(R.drawable.img_sin_foto)
                    .error(R.drawable.img_sin_foto)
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
            var contexto = vista.getRoot().getContext();
            vista.btnPrimario.setBackgroundTintList(ColorStateList.valueOf(contexto.getColor(
                    papelera ? R.color.accion_restaurar_suave : R.color.accion_editar_suave)));
            vista.btnPrimario.setTextColor(contexto.getColor(
                    papelera ? R.color.accion_restaurar : R.color.accion_editar));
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
