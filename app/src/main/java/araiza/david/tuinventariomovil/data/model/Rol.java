package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

/**
 * Roles que entiende la app. El backend ha devuelto históricamente tanto
 * "Admin"/"Administrador" como "User"/"Usuario", así que el parseo es tolerante.
 */
public enum Rol {
    ADMIN,
    USUARIO,
    DESCONOCIDO;

    public static Rol desde(@Nullable String valor) {
        if (valor == null) return DESCONOCIDO;
        String v = valor.trim();
        if (v.equalsIgnoreCase("admin") || v.equalsIgnoreCase("administrador")) return ADMIN;
        if (v.equalsIgnoreCase("user") || v.equalsIgnoreCase("usuario")) return USUARIO;
        return DESCONOCIDO;
    }

    public boolean esAdmin() {
        return this == ADMIN;
    }
}
