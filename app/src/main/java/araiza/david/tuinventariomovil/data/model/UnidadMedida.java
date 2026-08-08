package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * En qué se cuenta un producto.
 *
 * «Stock: 8» no dice lo mismo que «8 cajas»: la cifra sola obliga a recordar de
 * memoria en qué se mide cada cosa, y con un inventario mixto —piezas sueltas,
 * cajas, metros de cable— es una fuente segura de confusión al pedir o al contar.
 *
 * Se guarda el código y no el nombre traducido: el nombre lo resuelve la app, y
 * guardarlo en la base ataría los datos a un idioma.
 */
public enum UnidadMedida {

    PIEZA,
    CAJA,
    PAQUETE,
    KILO,
    LITRO,
    METRO;

    /** La que se asume cuando un producto no la tiene declarada. */
    public static final UnidadMedida POR_DEFECTO = PIEZA;

    /**
     * Interpreta el código guardado.
     *
     * Es tolerante a propósito: los productos creados antes de que existiera este
     * campo lo traen vacío, y un código desconocido —de una versión más nueva o de
     * un dato tocado a mano— no debe dejar el producto sin unidad.
     */
    public static UnidadMedida desde(@Nullable String codigo) {
        if (codigo == null) return POR_DEFECTO;

        String limpio = codigo.trim();
        if (limpio.isEmpty()) return POR_DEFECTO;

        for (UnidadMedida unidad : values()) {
            if (unidad.name().equalsIgnoreCase(limpio)) return unidad;
        }
        return POR_DEFECTO;
    }

    /** Código que viaja al servidor. */
    @NonNull
    public String codigo() {
        return name();
    }
}
