package araiza.david.tuinventariomovil.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import araiza.david.tuinventariomovil.R;
import araiza.david.tuinventariomovil.data.model.Producto;
import araiza.david.tuinventariomovil.databinding.DialogAjusteStockBinding;

/**
 * Ajuste rapido de existencias tras escanear un producto.
 *
 * Existe porque la accion mas frecuente del dia a dia -"entraron cinco", "salieron
 * dos"- obligaba a abrir el formulario completo del producto, con su foto, su
 * precio y su descripcion, para tocar un solo numero.
 *
 * El calculo vive en {@link Calculo}, separado de las vistas, para poder probarlo.
 */
public final class AjusteStockDialog {

    /** Que hacer con la cantidad escrita. */
    public enum Modo {
        /** Se suma a lo que ya habia. */
        ENTRADA,
        /** Se resta de lo que ya habia. */
        SALIDA,
        /** Sustituye al total, para cuadrar tras un conteo. */
        FIJAR
    }

    public interface Acciones {
        /**
         * @param nota motivo que quedara escrito en el historial del producto.
         */
        void alGuardar(@NonNull Producto producto, int nuevoStock, @Nullable String nota);

        void alAbrirFicha(@NonNull Producto producto);
    }

    private AjusteStockDialog() {
    }

    public static void mostrar(@NonNull Activity actividad, @NonNull Producto producto,
                               @NonNull Acciones acciones) {
        DialogAjusteStockBinding vista =
                DialogAjusteStockBinding.inflate(LayoutInflater.from(actividad));

        vista.tvNombreProducto.setText(producto.getNombre());
        vista.tvStockActual.setText(
                actividad.getString(R.string.ajuste_stock_actual, producto.getStock()));

        Estado estado = new Estado(actividad, vista, producto);
        estado.aplicarModo(Modo.ENTRADA);

        Dialog dialogo = new MaterialAlertDialogBuilder(actividad)
                .setTitle(R.string.titulo_ajuste_rapido)
                .setView(vista.getRoot())
                .setPositiveButton(R.string.accion_guardar, (d, w) ->
                        acciones.alGuardar(producto, estado.resultado(),
                                actividad.getString(estado.notaDelModo())))
                .setNegativeButton(R.string.accion_cancelar, null)
                .setNeutralButton(R.string.accion_abrir_ficha, (d, w) ->
                        acciones.alAbrirFicha(producto))
                .create();

        dialogo.setOnShowListener(d -> estado.enlazarBotonGuardar(dialogo));
        dialogo.show();
    }

    /** Mantiene sincronizados los controles, la previsualizacion y el boton Guardar. */
    private static final class Estado {

        private final Activity actividad;
        private final DialogAjusteStockBinding vista;
        private final Producto producto;

        private Modo modo = Modo.ENTRADA;

        @Nullable
        private Dialog dialogo;

        Estado(Activity actividad, DialogAjusteStockBinding vista, Producto producto) {
            this.actividad = actividad;
            this.vista = vista;
            this.producto = producto;

            vista.grupoModo.addOnButtonCheckedListener((grupo, id, marcado) -> {
                if (!marcado) return;
                if (id == R.id.btnModoSalida) {
                    aplicarModo(Modo.SALIDA);
                } else if (id == R.id.btnModoFijar) {
                    aplicarModo(Modo.FIJAR);
                } else {
                    aplicarModo(Modo.ENTRADA);
                }
            });

            vista.btnMenos.setOnClickListener(v -> sumarACantidad(-1));
            vista.btnMas.setOnClickListener(v -> sumarACantidad(1));

            vista.txtCantidad.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int i, int c, int a) {
                }

                @Override
                public void onTextChanged(CharSequence s, int i, int c, int a) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    refrescarResultado();
                }
            });
        }

        void enlazarBotonGuardar(Dialog dialogo) {
            this.dialogo = dialogo;
            refrescarResultado();
        }

        void aplicarModo(Modo nuevo) {
            modo = nuevo;
            // Al cuadrar un conteo lo natural es partir del total actual; al dar
            // entrada o salida, de cero.
            String inicial = nuevo == Modo.FIJAR
                    ? String.valueOf(Math.max(0, producto.getStock()))
                    : "0";
            vista.txtCantidad.setText(inicial);
            vista.txtCantidad.setSelection(inicial.length());

            int marcado = nuevo == Modo.SALIDA ? R.id.btnModoSalida
                    : nuevo == Modo.FIJAR ? R.id.btnModoFijar : R.id.btnModoEntrada;
            if (vista.grupoModo.getCheckedButtonId() != marcado) {
                vista.grupoModo.check(marcado);
            }

            // Sumar o restar de uno en uno no significa nada cuando se fija un total.
            boolean conPasos = nuevo != Modo.FIJAR;
            vista.btnMenos.setVisibility(conPasos ? android.view.View.VISIBLE
                    : android.view.View.GONE);
            vista.btnMas.setVisibility(conPasos ? android.view.View.VISIBLE
                    : android.view.View.GONE);

            refrescarResultado();
        }

        private void sumarACantidad(int paso) {
            int actual = Calculo.cantidadEscrita(vista.txtCantidad.getText());
            String nueva = String.valueOf(Math.max(0, actual + paso));
            vista.txtCantidad.setText(nueva);
            vista.txtCantidad.setSelection(nueva.length());
        }

        /** El motivo que se escribe en el historial sale del modo elegido. */
        int notaDelModo() {
            switch (modo) {
                case SALIDA:
                    return R.string.ajuste_salida;
                case FIJAR:
                    return R.string.ajuste_nota_conteo;
                case ENTRADA:
                default:
                    return R.string.ajuste_entrada;
            }
        }

        int resultado() {
            return Calculo.resultado(producto.getStock(), modo,
                    Calculo.cantidadEscrita(vista.txtCantidad.getText()));
        }

        private void refrescarResultado() {
            int cantidad = Calculo.cantidadEscrita(vista.txtCantidad.getText());
            int resultado = Calculo.resultado(producto.getStock(), modo, cantidad);
            boolean valido = resultado >= 0;

            if (valido) {
                vista.tvResultado.setText(
                        actividad.getString(R.string.ajuste_resultado, resultado));
                vista.tvResultado.setTextColor(colorDeResultado(resultado));
                vista.layoutCantidad.setError(null);
            } else {
                // Sacar mas de lo que hay es casi siempre un error de tecleo.
                vista.tvResultado.setText(R.string.ajuste_resultado_negativo);
                vista.tvResultado.setTextColor(
                        actividad.getColor(R.color.estado_agotado));
            }

            if (dialogo instanceof androidx.appcompat.app.AlertDialog) {
                ((androidx.appcompat.app.AlertDialog) dialogo)
                        .getButton(Dialog.BUTTON_POSITIVE)
                        .setEnabled(valido && resultado != producto.getStock());
            }
        }

        /** El color adelanta si el ajuste deja el producto en apuros. */
        private int colorDeResultado(int resultado) {
            int color;
            if (resultado <= 0) {
                color = R.color.estado_agotado;
            } else if (resultado <= araiza.david.tuinventariomovil.data.Preferencias
                    .obtener().umbralStockBajo()) {
                color = R.color.estado_bajo;
            } else {
                color = R.color.estado_ok;
            }
            return ColorStateList.valueOf(actividad.getColor(color)).getDefaultColor();
        }
    }

    /**
     * Aritmetica del ajuste, sin dependencias de Android para poder probarla.
     */
    public static final class Calculo {

        private Calculo() {
        }

        /** Lo escrito en el campo; 0 si esta vacio o no es un numero. */
        public static int cantidadEscrita(@Nullable CharSequence texto) {
            if (texto == null) return 0;
            String limpio = texto.toString().trim();
            if (limpio.isEmpty()) return 0;
            try {
                return Integer.parseInt(limpio);
            } catch (NumberFormatException e) {
                // El campo es numerico, pero un pegado o un numero enorme se cuelan.
                return 0;
            }
        }

        /**
         * @return las existencias que quedarian; negativo si el ajuste no es valido.
         */
        public static int resultado(int stockActual, @NonNull Modo modo, int cantidad) {
            if (cantidad < 0) return -1;
            switch (modo) {
                case SALIDA:
                    return stockActual - cantidad;
                case FIJAR:
                    return cantidad;
                case ENTRADA:
                default:
                    // Un inventario real no llega ni de lejos, pero desbordar el int
                    // convertiria una entrada en un stock negativo.
                    long suma = (long) stockActual + cantidad;
                    return suma > Integer.MAX_VALUE ? -1 : (int) suma;
            }
        }
    }
}
