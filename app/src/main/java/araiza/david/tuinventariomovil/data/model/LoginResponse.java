package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public final class LoginResponse {

    @SerializedName("rol")
    private String rol;

    @SerializedName("mensaje")
    private String mensaje;

    @SerializedName("exito")
    private boolean exito;

    @Nullable
    public String getRol() {
        return rol;
    }

    @Nullable
    public String getMensaje() {
        return mensaje;
    }

    public boolean isExito() {
        return exito;
    }
}
