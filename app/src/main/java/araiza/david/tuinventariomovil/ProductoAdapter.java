package araiza.david.tuinventariomovil;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import java.util.ArrayList;
import java.util.List;
import araiza.david.tuinventariomovil.db.DbProductos;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private Context context;
    private List<Producto> listaProductos;
    private List<Producto> listaOriginal;
    private boolean esAdmin;
    private boolean esPapelera;

    public ProductoAdapter(Context context, List<Producto> listaProductos, boolean esAdmin, boolean esPapelera) {
        this.context = context;
        this.listaProductos = listaProductos;
        this.listaOriginal = new ArrayList<>(listaProductos);
        this.esAdmin = esAdmin;
        this.esPapelera = esPapelera;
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
        holder.tvCodigo.setText("Cod: " + producto.getCodigo());
        holder.tvDescripcion.setText(producto.getDescripcion());

        if (esAdmin) {
            holder.btnEditar.setVisibility(View.VISIBLE);
            holder.btnEliminar.setVisibility(View.VISIBLE);

            if (esPapelera) {
                // MODO PAPELERA
                holder.btnEditar.setText("RESTAURAR");
                holder.btnEditar.setBackgroundColor(Color.parseColor("#4CAF50"));
                holder.btnEliminar.setText("BORRAR");
            } else {
                // MODO NORMAL ADMIN
                holder.btnEditar.setText("EDITAR");
                holder.btnEliminar.setText("ELIMINAR");
            }
        } else {
            // MODO USUARIO
            holder.btnEditar.setVisibility(View.GONE);
            holder.btnEliminar.setVisibility(View.GONE);
        }

        Glide.with(context)
                .asBitmap()
                .load(producto.getRutaImagen())
                .apply(new RequestOptions()
                        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                        .override(250, 250)
                        .centerCrop())
                .placeholder(android.R.drawable.ic_menu_camera)
                .error(android.R.drawable.ic_menu_camera)
                .into(holder.imgProducto);
    }

    @Override
    public int getItemCount() { return listaProductos.size(); }

    public void filtrar(String texto) {
        if (listaOriginal.isEmpty()) return;
        listaProductos.clear();
        if (texto.isEmpty()) {
            listaProductos.addAll(listaOriginal);
        } else {
            texto = texto.toLowerCase();
            for (Producto producto : listaOriginal) {
                if (producto.getNombre().toLowerCase().contains(texto) ||
                        producto.getCodigo().toLowerCase().contains(texto)) {
                    listaProductos.add(producto);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void actualizarLista(List<Producto> nuevaLista) {
        this.listaProductos.clear();
        this.listaProductos.addAll(nuevaLista);
        this.listaOriginal.clear();
        this.listaOriginal.addAll(nuevaLista);
        notifyDataSetChanged();
    }

    // --- ORDENAR POR PRECIO ---
    public void ordenarPorPrecio(final boolean ascendente) {
        java.util.Collections.sort(listaProductos, (p1, p2) -> ascendente ? Double.compare(p1.getPrecio(), p2.getPrecio()) : Double.compare(p2.getPrecio(), p1.getPrecio()));
        notifyDataSetChanged();
    }

    // --- ORDENAR POR NOMBRE (A-Z) ---
    public void ordenarPorNombreAZ() {
        java.util.Collections.sort(listaProductos, (p1, p2) -> p1.getNombre().compareToIgnoreCase(p2.getNombre()));
        notifyDataSetChanged();
    }

    // --- NUEVO: ORDENAR POR FECHA (USANDO ID) ---
    public void ordenarPorFecha(final boolean masRecientePrimero) {
        java.util.Collections.sort(listaProductos, (p1, p2) -> {
            // Convertimos el ID (String) a Long para comparar numéricamente
            long id1 = Long.parseLong(p1.getId());
            long id2 = Long.parseLong(p2.getId());

            if (masRecientePrimero) {
                // De mayor a menor (3, 2, 1)
                return Long.compare(id2, id1);
            } else {
                // De menor a mayor (1, 2, 3)
                return Long.compare(id1, id2);
            }
        });
        notifyDataSetChanged();
    }

    public class ProductoViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProducto;
        TextView tvNombre, tvPrecio, tvStock, tvDescripcion, tvCodigo;
        Button btnEditar, btnEliminar;

        public ProductoViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProducto = itemView.findViewById(R.id.imgProducto);
            tvNombre = itemView.findViewById(R.id.tvNombreProducto);
            tvPrecio = itemView.findViewById(R.id.tvPrecioProducto);
            tvStock = itemView.findViewById(R.id.tvStockProducto);
            tvCodigo = itemView.findViewById(R.id.tvCodigoProducto);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcionProducto);
            btnEditar = itemView.findViewById(R.id.btnEditar);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);

            btnEditar.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                Producto p = listaProductos.get(pos);
                if (esPapelera) {
                    DbProductos db = new DbProductos(context);
                    if(db.restaurarProducto(p.getId())) {
                        Toast.makeText(context, "Producto Restaurado", Toast.LENGTH_SHORT).show();
                        listaProductos.remove(pos);
                        notifyItemRemoved(pos);
                        if(context instanceof PapeleraActivity) ((PapeleraActivity)context).cargarDatosPapelera();
                    }
                } else {
                    Intent intent = new Intent(context, EditView.class);
                    intent.putExtra("ID_ENVIADO", p.getId());
                    context.startActivity(intent);
                }
            });

            btnEliminar.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                Producto p = listaProductos.get(pos);
                DbProductos db = new DbProductos(context);

                String titulo = esPapelera ? "Borrar Definitivamente" : "Mover a Papelera";
                String mensaje = esPapelera ? "Esto no se puede deshacer. ¿Seguro?" : "¿Enviar a la papelera?";

                new AlertDialog.Builder(context)
                        .setTitle(titulo)
                        .setMessage(mensaje)
                        .setPositiveButton("SÍ", (dialog, which) -> {
                            boolean exito;
                            if (esPapelera) {
                                exito = db.eliminarDefinitivamente(p.getId());
                            } else {
                                exito = db.moverAPapelera(p.getId());
                            }

                            if (exito) {
                                Toast.makeText(context, "Listo", Toast.LENGTH_SHORT).show();
                                listaProductos.remove(pos);
                                notifyItemRemoved(pos);
                                notifyItemRangeChanged(pos, listaProductos.size());
                            } else {
                                Toast.makeText(context, "Error BD", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            });
        }
    }
}