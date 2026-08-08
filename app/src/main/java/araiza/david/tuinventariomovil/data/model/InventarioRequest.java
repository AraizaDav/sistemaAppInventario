package araiza.david.tuinventariomovil.data.model;

import com.google.gson.annotations.SerializedName;

/** Lo que se envía al crear o renombrar un inventario. */
public final class InventarioRequest {

    @SerializedName("nombre")
    private final String nombre;

    public InventarioRequest(String nombre) {
        this.nombre = nombre;
    }
}
