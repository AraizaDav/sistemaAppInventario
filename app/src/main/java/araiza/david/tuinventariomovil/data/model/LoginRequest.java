package araiza.david.tuinventariomovil.data.model;

import com.google.gson.annotations.SerializedName;

public final class LoginRequest {

    @SerializedName("usuario")
    private final String usuario;

    @SerializedName("password")
    private final String password;

    public LoginRequest(String usuario, String password) {
        this.usuario = usuario;
        this.password = password;
    }

    public String getUsuario() {
        return usuario;
    }
}
