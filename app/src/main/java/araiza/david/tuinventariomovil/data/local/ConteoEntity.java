package araiza.david.tuinventariomovil.data.local;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Una línea de un recuento a medias.
 *
 * El conteo vivía solo en memoria: bastaba con que el sistema cerrara la app —o
 * con contestar un mensaje y volver tarde— para perder media hora de escaneos.
 *
 * Solo se guarda el id y lo contado; el resto de datos del producto se releen de
 * la tabla de productos al reanudar. Así la comparación se hace siempre contra las
 * existencias más recientes y no contra las que había cuando empezó el recuento.
 */
@Entity(tableName = "conteo", indices = {@Index("inventarioId")})
public class ConteoEntity {

    /**
     * El producto basta como clave: pertenece a un unico inventario, asi que dos
     * recuentos distintos nunca comparten linea.
     */
    @PrimaryKey
    public int productoId;

    /**
     * Inventario en el que se esta contando.
     *
     * Permite tener un recuento a medias en cada almacen a la vez: antes solo
     * cabia uno, y empezar a contar en otro inventario borraba el anterior sin
     * avisar.
     */
    public int inventarioId;

    public int contado;

    /**
     * Orden en que se fue escaneando. Se conserva para que al reanudar la lista
     * aparezca como se dejó, con lo último contado arriba.
     */
    public int orden;

    public ConteoEntity() {
    }

    /** Room usa el constructor sin argumentos; este es solo para el codigo. */
    @Ignore
    public ConteoEntity(int productoId, int contado, int orden) {
        this.productoId = productoId;
        this.contado = contado;
        this.orden = orden;
    }
}
