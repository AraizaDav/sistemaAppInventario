package araiza.david.tuinventariomovil.util;

import androidx.annotation.NonNull;

import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Convierte una selección de productos en un mensaje de texto plano.
 *
 * Sirve para pasar unas cuantas fichas por chat sin adjuntar nada: precio y
 * existencias son lo que casi siempre se pregunta, y en texto se leen igual en
 * cualquier aplicación.
 */
public final class ResumenProductos {

    private ResumenProductos() {
    }

    /** Textos con los que se compone el mensaje; salen de los recursos. */
    public static final class Plantilla {

        private final String encabezado;
        private final String linea;
        private final String pie;

        /**
         * @param linea formato con nombre, precio y unidades.
         * @param pie   formato con el número de productos.
         */
        public Plantilla(@NonNull String encabezado, @NonNull String linea,
                         @NonNull String pie) {
            this.encabezado = encabezado;
            this.linea = linea;
            this.pie = pie;
        }
    }

    public static String componer(@NonNull List<Producto> productos,
                                  @NonNull Plantilla plantilla) {
        StringBuilder mensaje = new StringBuilder(plantilla.encabezado);

        for (Producto producto : productos) {
            mensaje.append('\n').append(String.format(plantilla.linea,
                    producto.getNombre(),
                    Ui.moneda(producto.getPrecio()),
                    Math.max(0, producto.getStock())));
        }

        if (!productos.isEmpty()) {
            mensaje.append("\n\n").append(String.format(plantilla.pie, productos.size()));
        }
        return mensaje.toString();
    }
}
