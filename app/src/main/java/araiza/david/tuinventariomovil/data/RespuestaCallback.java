package araiza.david.tuinventariomovil.data;

/** Callback de dos ramas para las operaciones del repositorio. */
public interface RespuestaCallback<T> {

    void alCompletar(T dato);

    void alFallar(String mensaje);
}
