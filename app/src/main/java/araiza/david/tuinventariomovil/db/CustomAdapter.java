package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;

import araiza.david.tuinventariomovil.EditView;
import araiza.david.tuinventariomovil.R;

public class CustomAdapter extends RecyclerView.Adapter<CustomAdapter.MyViewHolder> {
    private Context context;
    private ArrayList id;
    private ArrayList tvNombreProducto;
    private ArrayList tvPrecio;
    private ArrayList tvStock;
    private ArrayList tvDescripcion;
    private ArrayList rutasArr;
    private boolean esModoAdmin;
    public CustomAdapter(Context context, ArrayList id, ArrayList tvNombreProducto, ArrayList tvPrecio, ArrayList tvStock, ArrayList tvDescripcion, ArrayList rutasArr, boolean esModoAdmin){
        this.context = context;
        this.id = id;
        this.tvNombreProducto = tvNombreProducto;
        this.tvPrecio = tvPrecio;
        this.tvStock = tvStock;
        this.tvDescripcion = tvDescripcion;
        this.rutasArr = rutasArr;
        this.esModoAdmin = esModoAdmin;
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.list_item_product, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        holder.product_name_txt.setText(String.valueOf(tvNombreProducto.get(position)));
        holder.product_price_txt.setText(String.valueOf(tvPrecio.get(position)));
        holder.product_stock_txt.setText(String.valueOf(tvStock.get(position)));
        holder.product_description_txt.setText(String.valueOf(tvDescripcion.get(position)));

        // --- LOGICA DE IMAGEN MEJORADA (Compatible con rutas de archivos reales) ---
        String rutaImagen = String.valueOf(rutasArr.get(position));
        try {
            if (rutaImagen != null && !rutaImagen.isEmpty()) {
                // Si es una ruta de archivo real (lo que hicimos en el paso anterior)
                File imgFile = new File(rutaImagen);
                if(imgFile.exists()){
                    holder.product_image.setImageURI(Uri.fromFile(imgFile));
                } else {
                    // Intento alternativo por si es una URI antigua
                    holder.product_image.setImageURI(Uri.parse(rutaImagen));
                }
            } else {
                holder.product_image.setImageResource(R.drawable.descarga); // Tu imagen por defecto
            }
        } catch (Exception e) {
            holder.product_image.setImageResource(R.drawable.descarga);
        }
    }

    @Override
    public int getItemCount() {
        return id.size();
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        TextView product_name_txt, product_price_txt, product_stock_txt, product_description_txt;
        ImageView product_image;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            product_name_txt = itemView.findViewById(R.id.tvNombreProducto);
            product_price_txt = itemView.findViewById(R.id.tvPrecioProducto);
            product_stock_txt = itemView.findViewById(R.id.tvStockProducto);
            product_description_txt = itemView.findViewById(R.id.tvDescripcionProducto);
            product_image = itemView.findViewById(R.id.imgProducto);


            if (esModoAdmin) {
                itemView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int pos = getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            Intent intent = new Intent(context, EditView.class);
                            intent.putExtra("ID_ENVIADO", String.valueOf(id.get(pos)));
                            context.startActivity(intent);
                        }
                    }
                });
            }
        }
    }
}
