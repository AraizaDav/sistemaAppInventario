package araiza.david.tuinventariomovil.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Resumen del estado del inventario en el servidor.
 *
 * Es lo que consulta el sondeo periódico: unas decenas de bytes en lugar del
 * inventario completo. Solo cuando {@link #firma()} no coincide con la que ya se
 * tiene merece la pena descargar la lista.
 */
public final class VersionInventario {

    @SerializedName("firma")
    private String firma;

    @SerializedName("activos")
    private int activos;

    @SerializedName("enPapelera")
    private int enPapelera;

    /** Requerido por Gson. */
    public VersionInventario() {
    }

    public String firma() {
        return firma != null ? firma : "";
    }

    public int activos() {
        return activos;
    }

    public int enPapelera() {
        return enPapelera;
    }
}
