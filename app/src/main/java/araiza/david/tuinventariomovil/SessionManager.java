package araiza.david.tuinventariomovil;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    SharedPreferences sharedPreferences;
    SharedPreferences.Editor editor;
    Context context;

    // Nombres de las llaves para guardar datos
    private static final String PREF_NAME = "InventarioSession";
    private static final String IS_LOGIN = "IsLoggedIn";
    public static final String KEY_ROL = "userRole";

    public SessionManager(Context context) {
        this.context = context;
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
    }

    // Guardar sesión
    public void crearSesionLogin(String rol) {
        editor.putBoolean(IS_LOGIN, true);
        editor.putString(KEY_ROL, rol);
        editor.commit(); // Guardar cambios
    }

    // Verificar si ya está logueado
    public boolean checkLogin() {
        return sharedPreferences.getBoolean(IS_LOGIN, false);
    }

    // Obtener el rol guardado (Admin o Usuario)
    public String getRol() {
        return sharedPreferences.getString(KEY_ROL, "");
    }

    // Cerrar sesión
    public void logoutUser() {
        // Borrar todos los datos
        editor.clear();
        editor.commit();
    }
}