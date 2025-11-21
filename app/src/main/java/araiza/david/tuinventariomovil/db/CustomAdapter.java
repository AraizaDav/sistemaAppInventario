package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.InputStream;
import java.util.ArrayList;

import araiza.david.tuinventariomovil.R;

public class CustomAdapter extends RecyclerView.Adapter<CustomAdapter.MyViewHolder> {
    private Context context;
    private ArrayList id;
    private ArrayList tvNombreProducto;
    private ArrayList tvPrecio;
    private ArrayList tvStock;
    private ArrayList tvDescripcion;
    private ArrayList rutasArr;
    public CustomAdapter(Context context, ArrayList id, ArrayList tvNombreProducto, ArrayList tvPrecio, ArrayList tvStock, ArrayList tvDescripcion, ArrayList<String> rutasArr){
        this.id = id;
        this.context = context;
        this.tvNombreProducto = tvNombreProducto;
        this.tvPrecio = tvPrecio;
        this.tvStock = tvStock;
        this.tvDescripcion = tvDescripcion;
        this.rutasArr = rutasArr;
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
        String uriString = String.valueOf(rutasArr.get(position));

        if (uriString != null && !uriString.isEmpty()) {
            try {
                Uri imageUri = Uri.parse(uriString);

                InputStream inputStream = context.getContentResolver().openInputStream(imageUri);

                if (inputStream != null) {
                    Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                    inputStream.close();

                    if (bitmap != null) {
                        holder.product_image.setImageBitmap(bitmap);
                    } else {
                        holder.product_image.setImageResource(R.drawable.descarga);
                    }
                } else {
                    holder.product_image.setImageResource(R.drawable.descarga);
                }
            } catch (Exception e) {
                holder.product_image.setImageResource(R.drawable.descarga);
            }
        } else {
            // La ruta estaba vacía en la DB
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
            product_price_txt = itemView.findViewById(R.id.tvPrecio);
            product_stock_txt = itemView.findViewById(R.id.tvStock);
            product_description_txt = itemView.findViewById(R.id.tvDescripcion);
            product_image = itemView.findViewById(R.id.ivProduct1);
        }
    }
}
