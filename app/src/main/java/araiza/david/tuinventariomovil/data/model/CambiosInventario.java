package araiza.david.tuinventariomovil.data.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Diferencias entre dos versiones del inventario.
 *
 * Se usa para avisar de lo que otra persona ha tocado mientras la pantalla estaba
 * abierta, sin tener que recargar la vista a ciegas.
 */
public final class CambiosInventario {

    private final List<Producto> nuevos;
    private final List<Producto> modificados;
    private final List<Producto> eliminados;

    private CambiosInventario(List<Producto> nuevos, List<Producto> modificados,
                              List<Producto> eliminados) {
        this.nuevos = nuevos;
        this.modificados = modificados;
        this.eliminados = eliminados;
    }

    public static CambiosInventario entre(List<Producto> antes, List<Producto> ahora) {
        Map<Integer, Producto> indiceAntes = porId(antes);
        Map<Integer, Producto> indiceAhora = porId(ahora);

        List<Producto> nuevos = new ArrayList<>();
        List<Producto> modificados = new ArrayList<>();
        List<Producto> eliminados = new ArrayList<>();

        for (Map.Entry<Integer, Producto> entrada : indiceAhora.entrySet()) {
            Producto anterior = indiceAntes.get(entrada.getKey());
            if (anterior == null) {
                nuevos.add(entrada.getValue());
            } else if (!anterior.equals(entrada.getValue())) {
                modificados.add(entrada.getValue());
            }
        }

        for (Map.Entry<Integer, Producto> entrada : indiceAntes.entrySet()) {
            if (!indiceAhora.containsKey(entrada.getKey())) {
                eliminados.add(entrada.getValue());
            }
        }

        return new CambiosInventario(nuevos, modificados, eliminados);
    }

    private static Map<Integer, Producto> porId(List<Producto> productos) {
        Map<Integer, Producto> indice = new HashMap<>(productos.size() * 2);
        for (Producto p : productos) {
            if (p.getId() != null) indice.put(p.getId(), p);
        }
        return indice;
    }

    public boolean hayCambios() {
        return !nuevos.isEmpty() || !modificados.isEmpty() || !eliminados.isEmpty();
    }

    public int total() {
        return nuevos.size() + modificados.size() + eliminados.size();
    }

    public List<Producto> nuevos() {
        return nuevos;
    }

    public List<Producto> modificados() {
        return modificados;
    }

    public List<Producto> eliminados() {
        return eliminados;
    }

    /**
     * El unico producto afectado, si el cambio se reduce a uno solo. Permite dar un
     * aviso concreto ("Cambió el stock de X") en lugar de un recuento.
     */
    @Nullable
    public Producto unico() {
        if (total() != 1) return null;
        if (!nuevos.isEmpty()) return nuevos.get(0);
        if (!modificados.isEmpty()) return modificados.get(0);
        return eliminados.get(0);
    }

    /** Que clase de cambio fue, cuando solo hubo uno. */
    public Tipo tipoUnico() {
        if (total() != 1) return Tipo.VARIOS;
        if (!nuevos.isEmpty()) return Tipo.NUEVO;
        if (!modificados.isEmpty()) return Tipo.MODIFICADO;
        return Tipo.ELIMINADO;
    }

    public enum Tipo {
        NUEVO,
        MODIFICADO,
        ELIMINADO,
        VARIOS
    }
}
