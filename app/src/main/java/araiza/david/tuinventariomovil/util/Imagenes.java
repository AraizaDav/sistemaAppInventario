package araiza.david.tuinventariomovil.util;

import androidx.annotation.Nullable;

import com.bumptech.glide.load.Key;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.signature.ObjectKey;

import araiza.david.tuinventariomovil.data.Preferencias;
import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Construye las peticiones de foto de producto para Glide.
 *
 * Las imágenes viajaban embebidas en Base64 dentro del JSON del inventario, lo que
 * obligaba a redescargarlas enteras cada vez que se refrescaba la lista. Ahora cada
 * foto tiene su propia dirección y su versión: Glide la guarda en disco y, mientras
 * la versión no cambie, no vuelve a pedirla al servidor —ni siquiera para
 * comprobarlo—, así que la app sigue mostrando las fotos sin conexión.
 */
public final class Imagenes {

    private Imagenes() {
    }

    /**
     * Dirección de la foto, o {@code null} si el producto no tiene. Glide entiende
     * el null y pinta directamente el recurso de reserva.
     */
    @Nullable
    public static GlideUrl url(@Nullable Producto producto) {
        if (producto == null || !producto.tieneImagen() || producto.getId() == null) {
            return null;
        }
        return new GlideUrl(Preferencias.obtener().urlServidor()
                + "api/productos/" + producto.getId() + "/imagen");
    }

    /**
     * Clave de caché. Al incluir la versión de la foto, sustituirla por otra invalida
     * la copia guardada sin necesidad de vaciar la caché entera.
     */
    public static Key firma(@Nullable Producto producto) {
        return new ObjectKey(producto != null ? producto.claveImagen() : "");
    }
}
