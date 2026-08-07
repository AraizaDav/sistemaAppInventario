package araiza.david.tuinventariomovil.util;

import androidx.annotation.Nullable;

import com.bumptech.glide.load.Key;
import com.bumptech.glide.signature.ObjectKey;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * De dónde sale la foto que hay que pintar.
 *
 * En el formulario conviven dos casos que Glide carga de forma distinta: la foto
 * que ya está guardada en el servidor, que se descarga por su dirección, y la que
 * el usuario acaba de hacer, que todavía solo existe en memoria como Base64.
 * Agrupar aquí el modelo y su clave de caché evita repartir ese «si es una o la
 * otra» por las pantallas.
 */
public final class FuenteImagen {

    private static final FuenteImagen NINGUNA = new FuenteImagen(null, new ObjectKey(""));

    /** Lo que se le pasa a {@code Glide.load()}; null si no hay foto. */
    @Nullable
    private final Object modelo;

    private final Key firma;

    private FuenteImagen(@Nullable Object modelo, Key firma) {
        this.modelo = modelo;
        this.firma = firma;
    }

    public static FuenteImagen ninguna() {
        return NINGUNA;
    }

    /** Foto recién elegida, aún sin subir. */
    public static FuenteImagen local(String base64) {
        if (base64 == null || base64.isEmpty()) return NINGUNA;
        // La clave no puede ser el propio Base64: ocuparía en la caché tanto como
        // la imagen. Tamaño más hash identifican la foto de sobra para esta sesión.
        String clave = "local:" + base64.length() + ":" + base64.hashCode();
        return new FuenteImagen(new ImagenBase64(clave, base64), new ObjectKey(clave));
    }

    /** Foto que el producto ya tiene guardada en el servidor. */
    public static FuenteImagen guardada(@Nullable Producto producto) {
        if (producto == null || !producto.tieneImagen()) return NINGUNA;
        return new FuenteImagen(Imagenes.url(producto), Imagenes.firma(producto));
    }

    @Nullable
    public Object modelo() {
        return modelo;
    }

    public Key firma() {
        return firma;
    }

    public boolean hay() {
        return modelo != null;
    }
}
