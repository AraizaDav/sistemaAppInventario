package araiza.david.tuinventariomovil.data;

import android.content.Context;
import android.content.SharedPreferences;

import araiza.david.tuinventariomovil.data.model.Rol;

/** Sesión local del usuario. Nunca guarda la contraseña. */
public final class SessionManager {

    private static final String PREF_NAME = "LoginSession";
    private static final String KEY_LOGUEADO = "isLoggedIn";
    private static final String KEY_USUARIO = "usuario";
    private static final String KEY_ROL = "rol";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void iniciarSesion(String usuario, Rol rol) {
        prefs.edit()
                .putBoolean(KEY_LOGUEADO, true)
                .putString(KEY_USUARIO, usuario)
                .putString(KEY_ROL, rol.name())
                .apply();
    }

    public boolean haySesion() {
        return prefs.getBoolean(KEY_LOGUEADO, false);
    }

    public Rol rol() {
        String guardado = prefs.getString(KEY_ROL, null);
        if (guardado == null) return Rol.DESCONOCIDO;
        try {
            return Rol.valueOf(guardado);
        } catch (IllegalArgumentException e) {
            // Sesión creada por una versión anterior, que guardaba el texto del backend.
            return Rol.desde(guardado);
        }
    }

    public String usuario() {
        return prefs.getString(KEY_USUARIO, "");
    }

    public void cerrarSesion() {
        prefs.edit().clear().apply();
    }
}
