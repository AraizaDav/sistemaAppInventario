package araiza.david.tuinventariomovil;

import androidx.recyclerview.widget.DiffUtil;
import java.util.List;

public class ProductoDiffCallback extends DiffUtil.Callback {

    private final List<Producto> oldList;
    private final List<Producto> newList;

    public ProductoDiffCallback(List<Producto> oldList, List<Producto> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList.size();
    }

    @Override
    public int getNewListSize() {
        return newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        // ID es String, así que usa equals
        return oldList.get(oldItemPosition).getId().equals(newList.get(newItemPosition).getId());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        Producto oldItem = oldList.get(oldItemPosition);
        Producto newItem = newList.get(newItemPosition);

        // CORRECCIÓN:
        // - Strings usan .equals()
        // - double e int usan ==
        return oldItem.getNombre().equals(newItem.getNombre()) &&
                oldItem.getPrecio() == newItem.getPrecio() &&
                oldItem.getStock() == newItem.getStock() &&
                oldItem.getDescripcion().equals(newItem.getDescripcion());
    }
}