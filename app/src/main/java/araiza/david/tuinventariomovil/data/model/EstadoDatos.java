package araiza.david.tuinventariomovil.data.model;

/**
 * Si lo que se está viendo viene del servidor o de la copia guardada.
 *
 * La app sigue funcionando sin cobertura, pero hasta ahora no lo decía: con el
 * servidor caído se veía el inventario de hace dos horas creyendo que era el de
 * ahora mismo, que es peor que no ver nada.
 */
public final class EstadoDatos {

    /** Lo normal: la última consulta al servidor funcionó. */
    public static final EstadoDatos AL_DIA = new EstadoDatos(false, 0L);

    private final boolean desconectado;
    private final long ultimoExito;

    private EstadoDatos(boolean desconectado, long ultimoExito) {
        this.desconectado = desconectado;
        this.ultimoExito = ultimoExito;
    }

    /**
     * @param ultimoExito cuándo se sincronizó por última vez, o 0 si nunca se ha
     *                    conseguido; ahí no hay antigüedad que anunciar.
     */
    public static EstadoDatos desconectado(long ultimoExito) {
        return new EstadoDatos(true, ultimoExito);
    }

    public boolean desconectado() {
        return desconectado;
    }

    public long ultimoExito() {
        return ultimoExito;
    }

    /** True si hay una fecha de sincronización que mostrar. */
    public boolean sabeCuando() {
        return ultimoExito > 0L;
    }
}
