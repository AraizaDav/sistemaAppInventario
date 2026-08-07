package araiza.david.tuinventariomovil.util;

/**
 * Decide cada cuanto toca volver a preguntar al servidor.
 *
 * Mientras no cambia nada el intervalo se va doblando hasta un techo, y vuelve al
 * minimo en cuanto aparece un cambio: si alguien esta trabajando en el inventario
 * se sigue al momento, y si esta en reposo no se gastan datos en balde.
 *
 * Es logica pura a proposito, separada del Handler que la usa, para poder probarla.
 */
public final class RitmoSincronizacion {

    private final long minimoMs;
    private final long maximoMs;

    private long intervaloMs;

    public RitmoSincronizacion(long minimoMs, long maximoMs) {
        if (minimoMs <= 0 || maximoMs < minimoMs) {
            throw new IllegalArgumentException(
                    "Intervalos invalidos: " + minimoMs + ".." + maximoMs);
        }
        this.minimoMs = minimoMs;
        this.maximoMs = maximoMs;
        this.intervaloMs = minimoMs;
    }

    /** Espera actual, sin modificarla. */
    public long intervaloMs() {
        return intervaloMs;
    }

    /** Vuelve al ritmo rapido. Se usa al entrar de nuevo en la pantalla. */
    public long reiniciar() {
        intervaloMs = minimoMs;
        return intervaloMs;
    }

    /**
     * Calcula la proxima espera segun el resultado de la ultima comprobacion.
     *
     * @param huboCambios true si el servidor devolvio algo distinto.
     * @return milisegundos hasta la siguiente consulta.
     */
    public long siguiente(boolean huboCambios) {
        if (huboCambios) {
            intervaloMs = minimoMs;
        } else {
            intervaloMs = Math.min(maximoMs, intervaloMs * 2);
        }
        return intervaloMs;
    }
}
