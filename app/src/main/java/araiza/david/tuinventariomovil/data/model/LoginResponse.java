package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Lo que devuelve el servidor al iniciar sesión.
 *
 * Llevaba un campo {@code exito} que el backend nunca ha enviado: siempre llegaba
 * como false y no lo miraba nadie. El acceso se decide por el código HTTP —200 es
 * entrar, 401 es contraseña incorrecta— y el rol es lo único que hace falta leer.
 */
public final class LoginResponse {

    @SerializedName("rol")
    private String rol;

    @SerializedName("mensaje")
    private String mensaje;

    @Nullable
    public String getRol() {
        return rol;
    }

    @Nullable
    public String getMensaje() {
        return mensaje;
    }
}
