package araiza.david.tuinventariomovil.util;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Modelo que Glide usa para cargar una imagen que llega embebida en el JSON.
 *
 * La clave de cache es corta y estable (id del producto + tamano del payload); si
 * se usara el propio Base64 como clave, cada entrada de cache pesaria tanto como
 * la imagen.
 */
public final class ImagenBase64 {

    private final String clave;
    private final String datos;

    public ImagenBase64(@NonNull String clave, @NonNull String datos) {
        this.clave = clave;
        this.datos = datos;
    }

    @NonNull
    public String clave() {
        return clave;
    }

    /** Base64 sin el posible prefijo `data:image/...;base64,`. */
    @NonNull
    public String base64Limpio() {
        int coma = datos.indexOf(',');
        return coma >= 0 ? datos.substring(coma + 1) : datos;
    }

    public boolean vacia() {
        return datos.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ImagenBase64)) return false;
        return clave.equals(((ImagenBase64) o).clave);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clave);
    }
}
