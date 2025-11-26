package araiza.david.tuinventariomovil;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.DiffUtil;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.request.RequestOptions;

import java.util.ArrayList;
import java.util.List;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private Context context;
    private List<Producto> listaProductos;
    private List<Producto> listaOriginal;
    private boolean esAdmin; // <--- 1. NUEVA VARIABLE

    // 2. CONSTRUCTOR ACTUALIZADO (Ahora recibe 'esAdmin')
    public ProductoAdapter(Context context, List<Producto> listaProductos, boolean esAdmin) {
        this.context = context;
        this.listaProductos = listaProductos;
        this.listaOriginal = new ArrayList<>(listaProductos);
        this.esAdmin = esAdmin; // Guardamos el estado
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.activity_list_product_admin, parent, false);
        return new ProductoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int position) {
        Producto producto = listaProductos.get(position);
        holder.tvNombre.setText(producto.getNombre());
        holder.tvPrecio.setText("Precio: $" + producto.getPrecio());
        holder.tvStock.setText("Stock: " + producto.getStock());
        holder.tvDescripcion.setText(producto.getDescripcion());

        // 3. LÓGICA PARA OCULTAR BOTONES
        if (esAdmin) {
            holder.btnEditar.setVisibility(View.VISIBLE);
            holder.btnEliminar.setVisibility(View.VISIBLE);
        } else {
            holder.btnEditar.setVisibility(View.GONE);   // GONE hace que desaparezca y no ocupe espacio
            holder.btnEliminar.setVisibility(View.GONE);
        }

        Glide.with(context)
                .asBitmap()
                .load(producto.getRutaImagen())
                .apply(new RequestOptions()
                        .format(DecodeFormat.PREFER_RGB_565)
                        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                        .override(250, 250)
                        .centerCrop())
                .thumbnail(0.1f)
                .into(holder.imgProducto);
    }

    @Override
    public int getItemCount() {
        return listaProductos.size();
    }

    public void filtrar(String texto) {
        listaProductos.clear();
        if (texto.isEmpty()) {
            listaProductos.addAll(listaOriginal);
        } else {
            texto = texto.toLowerCase();
            for (Producto producto : listaOriginal) {
                if (producto.getNombre().toLowerCase().contains(texto)) {
                    listaProductos.add(producto);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void actualizarLista(List<Producto> nuevaLista) {
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new ProductoDiffCallback(this.listaProductos, nuevaLista));
        this.listaProductos.clear();
        this.listaProductos.addAll(nuevaLista);
        // IMPORTANTE: Actualizar también la lista original para que el buscador funcione
        this.listaOriginal.clear();
        this.listaOriginal.addAll(nuevaLista);

        diffResult.dispatchUpdatesTo(this);
    }

    public class ProductoViewHolder extends RecyclerView.ViewHolder {

        ImageView imgProducto;
        TextView tvNombre, tvPrecio, tvStock, tvDescripcion;
        Button btnEditar, btnEliminar;

        public ProductoViewHolder(@NonNull View itemView) {
            super(itemView);

            imgProducto = itemView.findViewById(R.id.imgProducto);
            tvNombre = itemView.findViewById(R.id.tvNombreProducto);
            tvPrecio = itemView.findViewById(R.id.tvPrecioProducto);
            tvStock = itemView.findViewById(R.id.tvStockProducto);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcionProducto);

            btnEditar = itemView.findViewById(R.id.btnEditar);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);

            // Los listeners solo funcionan si los botones son visibles, así que no hay riesgo aquí
            btnEliminar.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    new AlertDialog.Builder(context)
                            .setTitle("Eliminar producto")
                            .setMessage("¿Estás seguro de que deseas eliminar este producto?")
                            .setPositiveButton("Sí, eliminar", (dialog, which) -> {
                                listaProductos.remove(position);
                                notifyItemRemoved(position);
                                notifyItemRangeChanged(position, listaProductos.size());
                                Toast.makeText(context, "Producto eliminado", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss()).show();
                }
            });

            btnEditar.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Producto producto = listaProductos.get(position);

                    Intent intent = new Intent(context, EditView.class);

                    intent.putExtra("ID_ENVIADO", producto.getId());

                    intent.putExtra("nombre", producto.getNombre());

                    context.startActivity(intent);
                }
            });
        }
    }
}