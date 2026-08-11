package araiza.david.tuinventariomovil.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Conteo;
import araiza.david.tuinventariomovil.databinding.ItemConteoBinding;

/** Lineas de un recuento en curso, con lo contado frente a lo registrado. */
public class ConteoAdapter extends ListAdapter<Conteo.Linea, ConteoAdapter.LineaViewHolder> {

    public interface Acciones {
        void alCambiar(@NonNull Conteo.Linea linea, int delta);

        void alPulsar(@NonNull Conteo.Linea linea);
    }

    private static final DiffUtil.ItemCallback<Conteo.Linea> DIFF =
            new DiffUtil.ItemCallback<Conteo.Linea>() {
                @Override
                public boolean areItemsTheSame(@NonNull Conteo.Linea vieja,
                                               @NonNull Conteo.Linea nueva) {
                    return Objects.equals(vieja.producto().getId(), nueva.producto().getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Conteo.Linea vieja,
                                                  @NonNull Conteo.Linea nueva) {
                    return vieja.contado() == nueva.contado()
                            && vieja.registrado() == nueva.registrado();
                }
            };

    private final Acciones acciones;

    public ConteoAdapter(@NonNull Acciones acciones) {
        super(DIFF);
        this.acciones = acciones;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int posicion) {
        Integer id = getItem(posicion).producto().getId();
        return id != null ? id : RecyclerView.NO_ID;
    }

    @NonNull
    @Override
    public LineaViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new LineaViewHolder(ItemConteoBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull LineaViewHolder holder, int posicion) {
        holder.enlazar(getItem(posicion));
    }

    public class LineaViewHolder extends RecyclerView.ViewHolder {

        private final ItemConteoBinding vista;

        LineaViewHolder(ItemConteoBinding vista) {
            super(vista.getRoot());
            this.vista = vista;

            vista.btnRestarConteo.setOnClickListener(v -> conLinea(linea ->
                    acciones.alCambiar(linea, -1)));
            vista.btnSumarConteo.setOnClickListener(v -> conLinea(linea ->
                    acciones.alCambiar(linea, 1)));
            vista.getRoot().setOnClickListener(v -> conLinea(acciones::alPulsar));
        }

        void enlazar(Conteo.Linea linea) {
            var contexto = vista.getRoot().getContext();

            vista.tvNombreConteo.setText(linea.producto().getNombre());
            vista.tvContadoConteo.setText(String.valueOf(linea.contado()));

            int diferencia = linea.diferencia();
            String comparacion;
            int color;

            // El texto dice directamente si sobra o falta: obligar a restar dos
            // cifras mentalmente, con el movil en una mano, es pedir errores.
            if (diferencia == 0) {
                comparacion = contexto.getResources().getQuantityString(
                        R.plurals.conteo_cuadra, linea.registrado(), linea.registrado());
                color = R.color.estado_ok;
            } else if (diferencia > 0) {
                comparacion = contexto.getString(R.string.conteo_sobran,
                        linea.contado(), linea.registrado(), diferencia);
                color = R.color.estado_bajo;
            } else {
                comparacion = contexto.getString(R.string.conteo_faltan,
                        linea.contado(), linea.registrado(), -diferencia);
                color = R.color.estado_agotado;
            }

            vista.tvComparacionConteo.setText(comparacion);
            vista.tvComparacionConteo.setTextColor(contexto.getColor(color));
        }

        private void conLinea(Accion accion) {
            int posicion = getBindingAdapterPosition();
            if (posicion != RecyclerView.NO_POSITION) accion.ejecutar(getItem(posicion));
        }
    }

    private interface Accion {
        void ejecutar(Conteo.Linea linea);
    }
}
