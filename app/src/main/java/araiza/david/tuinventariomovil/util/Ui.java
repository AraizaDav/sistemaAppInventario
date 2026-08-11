package araiza.david.tuinventariomovil.util;

import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.Locale;

/** Ayudas de presentacion compartidas por todas las pantallas. */
public final class Ui {

    private static final Locale MX = Locale.forLanguageTag("es-MX");

    private Ui() {
    }

    /**
     * Reserva espacio para las barras del sistema.
     *
     * Desde Android 15 (targetSdk 35+) el modo edge-to-edge es obligatorio y
     * `android:statusBarColor` se ignora: sin esto, la toolbar quedaria debajo de
     * la barra de estado.
     */
    public static void aplicarInsetsDeSistema(@NonNull View raiz) {
        final int paddingIzq = raiz.getPaddingLeft();
        final int paddingArriba = raiz.getPaddingTop();
        final int paddingDer = raiz.getPaddingRight();
        final int paddingAbajo = raiz.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(raiz, (vista, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            vista.setPadding(
                    paddingIzq + barras.left,
                    paddingArriba + barras.top,
                    paddingDer + barras.right,
                    paddingAbajo + barras.bottom);
            // Se devuelven sin consumir: el Snackbar tambien los necesita para no
            // quedar debajo de la barra de navegacion.
            return insets;
        });
    }

    /**
     * Como {@link #aplicarInsetsDeSistema}, pero sin reservar el borde superior.
     *
     * La usan las pantallas cuya cabecera de marca sangra por debajo de la barra
     * de estado: ahi el hueco de arriba no va en la raiz sino dentro de la propia
     * cabecera, con {@link #separarDeLaBarraDeEstado}, para que el degradado
     * llegue al borde de la pantalla en lugar de empezar debajo del reloj.
     */
    public static void aplicarInsetsSinBordeSuperior(@NonNull View raiz) {
        final int paddingIzq = raiz.getPaddingLeft();
        final int paddingDer = raiz.getPaddingRight();
        final int paddingAbajo = raiz.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(raiz, (vista, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            vista.setPadding(
                    paddingIzq + barras.left,
                    vista.getPaddingTop(),
                    paddingDer + barras.right,
                    paddingAbajo + barras.bottom);
            return insets;
        });
    }

    /** Baja el contenido de una vista lo que ocupe la barra de estado. */
    public static void separarDeLaBarraDeEstado(@NonNull View vista) {
        final int paddingArriba = vista.getPaddingTop();

        ViewCompat.setOnApplyWindowInsetsListener(vista, (v, insets) -> {
            int alto = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(
                    v.getPaddingLeft(),
                    paddingArriba + alto,
                    v.getPaddingRight(),
                    v.getPaddingBottom());
            return insets;
        });
    }

    public static String moneda(double valor) {
        return NumberFormat.getCurrencyInstance(MX).format(valor);
    }

    public static void aviso(@NonNull View ancla, @NonNull CharSequence texto) {
        Snackbar.make(ancla, texto, Snackbar.LENGTH_LONG).show();
    }

    public static String texto(@NonNull EditText campo) {
        CharSequence contenido = campo.getText();
        return contenido != null ? contenido.toString().trim() : "";
    }
}
