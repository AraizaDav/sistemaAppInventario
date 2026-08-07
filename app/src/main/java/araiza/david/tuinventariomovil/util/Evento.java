package araiza.david.tuinventariomovil.util;

import androidx.annotation.Nullable;

/**
 * Contenido que sólo debe consumirse una vez. Evita que un mensaje de error se
 * vuelva a mostrar cuando la Activity se recrea al rotar.
 */
public final class Evento<T> {

    private final T contenido;
    private boolean consumido;

    public Evento(T contenido) {
        this.contenido = contenido;
    }

    @Nullable
    public T consumir() {
        if (consumido) return null;
        consumido = true;
        return contenido;
    }
}
