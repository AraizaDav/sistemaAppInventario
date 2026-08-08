package araiza.david.tuinventariomovil.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Inventario;
import araiza.david.tuinventariomovil.databinding.ItemInventarioBinding;

/** Lista de inventarios, con el activo marcado. */
public class InventarioAdapter
        extends ListAdapter<Inventario, InventarioAdapter.InventarioViewHolder> {

    public interface Acciones {
        /** Toque en la tarjeta: pasa a trabajar con ese inventario. */
        void alElegir(@NonNull Inventario inventario);

        /** Menú de tres puntos: renombrar o borrar. */
        void alPedirOpciones(@NonNull Inventario inventario);
    }

    private static final DiffUtil.ItemCallback<Inventario> DIFF =
            new DiffUtil.ItemCallback<Inventario>() {
                @Override
                public boolean areItemsTheSame(@NonNull Inventario viejo,
                                               @NonNull Inventario nuevo) {
                    return viejo.getId() == nuevo.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Inventario viejo,
                                                  @NonNull Inventario nuevo) {
                    return viejo.getNombre().equals(nuevo.getNombre())
                            && viejo.getProductos() == nuevo.getProductos()
                            && viejo.getEnPapelera() == nuevo.getEnPapelera();
                }
            };

    private final Acciones acciones;

    /** Cuál está seleccionado; se repinta solo la fila que cambia. */
    private int activo;

    public InventarioAdapter(@NonNull Acciones acciones) {
        super(DIFF);
        this.acciones = acciones;
        setHasStableIds(true);
    }

    public void setActivo(int nuevo) {
        int anterior = activo;
        activo = nuevo;

        for (int i = 0; i < getItemCount(); i++) {
            int id = getItem(i).getId();
            if (id == anterior || id == nuevo) notifyItemChanged(i);
        }
    }

    @Override
    public long getItemId(int posicion) {
        return getItem(posicion).getId();
    }

    @NonNull
    @Override
    public InventarioViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new InventarioViewHolder(ItemInventarioBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull InventarioViewHolder holder, int posicion) {
        holder.enlazar(getItem(posicion));
    }

    public class InventarioViewHolder extends RecyclerView.ViewHolder {

        private final ItemInventarioBinding vista;

        InventarioViewHolder(ItemInventarioBinding vista) {
            super(vista.getRoot());
            this.vista = vista;

            vista.getRoot().setOnClickListener(v -> conInventario(acciones::alElegir));
            vista.btnOpcionesInventario.setOnClickListener(v ->
                    conInventario(acciones::alPedirOpciones));
        }

        void enlazar(Inventario inventario) {
            var contexto = vista.getRoot().getContext();
            boolean esActivo = inventario.getId() == activo;

            vista.tvNombreInventario.setText(inventario.getNombre());
            // Invisible y no oculto: así el texto no se desplaza al cambiar de uno
            // a otro, que se vería como un salto.
            vista.iconoActivo.setVisibility(esActivo ? View.VISIBLE : View.INVISIBLE);

            String resumen = contexto.getResources().getQuantityString(
                    R.plurals.conteo_productos, inventario.getProductos(),
                    inventario.getProductos());
            if (inventario.getEnPapelera() > 0) {
                resumen += " · " + contexto.getString(
                        R.string.inventario_en_papelera, inventario.getEnPapelera());
            }
            vista.tvResumenInventario.setText(resumen);

            vista.getRoot().setContentDescription(esActivo
                    ? contexto.getString(R.string.desc_inventario_activo_con_nombre,
                    inventario.getNombre(), resumen)
                    : contexto.getString(R.string.desc_inventario, inventario.getNombre(),
                    resumen));
        }

        private void conInventario(Accion accion) {
            int posicion = getBindingAdapterPosition();
            if (posicion != RecyclerView.NO_POSITION) accion.ejecutar(getItem(posicion));
        }
    }

    private interface Accion {
        void ejecutar(Inventario inventario);
    }
}
