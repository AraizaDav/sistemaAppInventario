package araiza.david.tuinventariomovil.db;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import araiza.david.tuinventariomovil.R;

public class CustomAdapter extends RecyclerView.Adapter<CustomAdapter.MyViewHolder> {
    private Context context;
    private ArrayList id;
    private ArrayList tvNombreProducto;
    private ArrayList tvPrecio;
    private ArrayList tvStock;
    private ArrayList tvDescripcion;
    public CustomAdapter(Context context, ArrayList id, ArrayList tvNombreProducto, ArrayList tvPrecio, ArrayList tvStock, ArrayList tvDescripcion){
        this.id = id;
        this.context = context;
        this.tvNombreProducto = tvNombreProducto;
        this.tvPrecio = tvPrecio;
        this.tvStock = tvStock;
        this.tvDescripcion = tvDescripcion;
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

    }

    @Override
    public int getItemCount() {
        return id.size();
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        TextView product_name_txt, product_price_txt, product_stock_txt, product_description_txt;
        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            product_name_txt = itemView.findViewById(R.id.tvNombreProducto);
            product_price_txt = itemView.findViewById(R.id.tvPrecio);
            product_stock_txt = itemView.findViewById(R.id.tvStock);
            product_description_txt = itemView.findViewById(R.id.tvDescripcion);

        }
    }
}
