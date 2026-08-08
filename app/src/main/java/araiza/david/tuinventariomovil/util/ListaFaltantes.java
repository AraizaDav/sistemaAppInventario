package araiza.david.tuinventariomovil.util;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Arma la lista de lo que hay que reponer.
 *
 * La app ya sabe qué está agotado y qué está bajo mínimos, pero esa información
 * había que ir a buscarla producto por producto. Esto la convierte en un mensaje
 * que se pega en WhatsApp camino del proveedor.
 *
 * No genera órdenes de compra ni conoce proveedores a propósito: el objetivo es
 * responder «¿qué me falta?» sin convertir la app en un ERP.
 */
public final class ListaFaltantes {

    private ListaFaltantes() {
    }

    /** Textos con los que se compone el mensaje; salen de los recursos. */
    public static final class Plantilla {

        private final String encabezado;
        private final String lineaAgotado;
        private final String lineaBajo;
        private final String pie;

        /**
         * @param lineaAgotado formato con el nombre, p. ej. {@code "- %1$s: AGOTADO"}
         * @param lineaBajo    formato con nombre y unidades restantes
         * @param pie          formato con el número de productos
         */
        public Plantilla(@NonNull String encabezado, @NonNull String lineaAgotado,
                         @NonNull String lineaBajo, @NonNull String pie) {
            this.encabezado = encabezado;
            this.lineaAgotado = lineaAgotado;
            this.lineaBajo = lineaBajo;
            this.pie = pie;
        }
    }

    /**
     * Productos que necesitan reposición, de más urgente a menos.
     *
     * Lo agotado va primero porque es lo que ya no se puede vender; dentro de cada
     * grupo manda el que menos unidades tiene.
     */
    public static List<Producto> candidatos(@NonNull List<Producto> inventario, int umbral) {
        List<Producto> faltantes = new ArrayList<>();
        for (Producto producto : inventario) {
            if (producto.isEnPapelera()) continue;
            if (producto.getStock() <= Math.max(0, umbral)) {
                faltantes.add(producto);
            }
        }

        Collections.sort(faltantes, (uno, otro) -> {
            int diferencia = Integer.compare(uno.getStock(), otro.getStock());
            if (diferencia != 0) return diferencia;
            return uno.getNombre().compareToIgnoreCase(otro.getNombre());
        });
        return faltantes;
    }

    /**
     * Convierte la selección en un mensaje de texto plano.
     *
     * Sin tablas ni caracteres raros: tiene que leerse bien en cualquier chat.
     */
    public static String componer(@NonNull List<Producto> seleccionados,
                                  @NonNull Plantilla plantilla) {
        StringBuilder mensaje = new StringBuilder(plantilla.encabezado);

        for (Producto producto : seleccionados) {
            mensaje.append('\n');
            if (producto.getStock() <= 0) {
                mensaje.append(String.format(plantilla.lineaAgotado, producto.getNombre()));
            } else {
                mensaje.append(String.format(plantilla.lineaBajo,
                        producto.getNombre(), producto.getStock()));
            }
        }

        if (!seleccionados.isEmpty()) {
            mensaje.append("\n\n")
                    .append(String.format(plantilla.pie, seleccionados.size()));
        }
        return mensaje.toString();
    }

    /** Descripción corta de cada producto para la lista de selección. */
    public static String resumen(@NonNull Producto producto, @NonNull String agotado,
                                 @NonNull String formatoQuedan) {
        return producto.getStock() <= 0
                ? producto.getNombre() + " — " + agotado
                : producto.getNombre() + " — "
                + String.format(formatoQuedan, producto.getStock());
    }
}
