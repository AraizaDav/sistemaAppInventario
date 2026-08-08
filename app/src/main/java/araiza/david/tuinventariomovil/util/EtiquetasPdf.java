package araiza.david.tuinventariomovil.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Genera una hoja de etiquetas imprimibles con el código de barras de cada producto.
 *
 * La app ya sabe dibujar códigos de barras en pantalla; esto los lleva al papel,
 * que es donde sirven para pegarlos en la caja o el estante. Se usa el
 * {@link PdfDocument} del sistema en lugar de una librería de PDF, igual que el
 * exportador de Excel se escribe a mano: el resultado es un archivo estándar sin
 * añadir megabytes a la app.
 *
 * Todo se mide en puntos PostScript (1/72 de pulgada), que es la unidad del PDF y
 * la que hace que la etiqueta salga del mismo tamaño en cualquier impresora.
 */
public final class EtiquetasPdf {

    private static final String MIME = "application/pdf";

    /** A4 en puntos: 210 x 297 mm. */
    private static final int ANCHO_PAGINA = 595;
    private static final int ALTO_PAGINA = 842;

    /** Margen de seguridad: casi ninguna impresora doméstica llega al borde. */
    private static final int MARGEN = 32;

    private static final int COLUMNAS = 2;
    private static final int FILAS = 6;

    /** Separación entre etiquetas, para poder recortarlas con tijera. */
    private static final int SEPARACION = 12;

    /** Resolución del código de barras que se dibuja dentro de cada etiqueta. */
    private static final int ANCHO_CODIGO_PX = 600;
    private static final int ALTO_CODIGO_PX = 160;

    private EtiquetasPdf() {
    }

    public interface Resultado {
        void alTerminar(@Nullable Descargas.Guardado archivo, int etiquetas,
                        @Nullable String error);
    }

    /**
     * Escribe el PDF en segundo plano.
     *
     * @param resultado recibe cuántas etiquetas se generaron; los productos sin
     *                  código de barras se descartan, porque una etiqueta sin
     *                  código no sirve para nada.
     */
    public static void generarAsync(@NonNull Context context,
                                    @NonNull List<Producto> productos,
                                    @NonNull Resultado resultado) {
        Context app = context.getApplicationContext();

        AppExecutors.enSegundoPlano(() -> {
            List<Producto> conCodigo = new ArrayList<>();
            for (Producto producto : productos) {
                if (!producto.getCodigo().isEmpty()) conCodigo.add(producto);
            }

            if (conCodigo.isEmpty()) {
                AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(null, 0, null));
                return;
            }

            try {
                Descargas.Guardado guardado = escribir(app, conCodigo);
                int total = conCodigo.size();
                AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(guardado, total, null));
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                AppExecutors.enHiloPrincipal(
                        () -> resultado.alTerminar(null, 0, e.getMessage()));
            }
        });
    }

    private static Descargas.Guardado escribir(Context context, List<Producto> productos)
            throws IOException {
        String marca = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());

        // El documento se compone entero antes de abrir el archivo de destino: si
        // el dibujo fallara a medias, no queda un PDF roto en Descargas.
        PdfDocument documento = new PdfDocument();
        try {
            dibujarPaginas(documento, productos);
            return Descargas.guardar(context, "etiquetas_" + marca + ".pdf", MIME,
                    documento::writeTo);
        } finally {
            documento.close();
        }
    }

    private static void dibujarPaginas(PdfDocument documento, List<Producto> productos) {
        int porPagina = COLUMNAS * FILAS;
        int anchoCelda = (ANCHO_PAGINA - 2 * MARGEN - (COLUMNAS - 1) * SEPARACION) / COLUMNAS;
        int altoCelda = (ALTO_PAGINA - 2 * MARGEN - (FILAS - 1) * SEPARACION) / FILAS;

        Pinceles pinceles = new Pinceles();
        int numeroPagina = 1;

        for (int desde = 0; desde < productos.size(); desde += porPagina) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(
                    ANCHO_PAGINA, ALTO_PAGINA, numeroPagina++).create();
            PdfDocument.Page pagina = documento.startPage(info);
            Canvas lienzo = pagina.getCanvas();

            int hasta = Math.min(desde + porPagina, productos.size());
            for (int i = desde; i < hasta; i++) {
                int posicion = i - desde;
                int columna = posicion % COLUMNAS;
                int fila = posicion / COLUMNAS;

                int x = MARGEN + columna * (anchoCelda + SEPARACION);
                int y = MARGEN + fila * (altoCelda + SEPARACION);

                dibujarEtiqueta(lienzo, pinceles, productos.get(i), x, y, anchoCelda, altoCelda);
            }

            documento.finishPage(pagina);
        }
    }

    private static void dibujarEtiqueta(Canvas lienzo, Pinceles pinceles, Producto producto,
                                        int x, int y, int ancho, int alto) {
        // Marco punteado: marca por dónde recortar sin gastar tinta de más.
        lienzo.drawRect(x, y, x + ancho, y + alto, pinceles.marco);

        int margenInterno = 10;
        int izquierda = x + margenInterno;
        int anchoUtil = ancho - 2 * margenInterno;

        // Nombre y precio comparten linea: el nombre a la izquierda y el precio
        // pegado al borde derecho. El nombre cede justo el ancho que ocupa el
        // precio, o al imprimirse uno largo se montarian el uno sobre el otro.
        int lineaSuperior = y + margenInterno + 12;
        String precio = Ui.moneda(producto.getPrecio());
        float anchoPrecio = pinceles.precio.measureText(precio);

        CharSequence nombre = TextUtils.ellipsize(producto.getNombre(), pinceles.nombre,
                Math.max(0f, anchoUtil - anchoPrecio - 8), TextUtils.TruncateAt.END);

        lienzo.drawText(nombre.toString(), izquierda, lineaSuperior, pinceles.nombre);
        lienzo.drawText(precio, x + ancho - margenInterno, lineaSuperior, pinceles.precio);

        // El codigo de barras ocupa el resto de la etiqueta.
        int arribaCodigo = lineaSuperior + 10;
        int altoCodigo = (y + alto - margenInterno - 12) - arribaCodigo;
        if (altoCodigo > 20) {
            Bitmap imagen = CodigoBarras.generar(
                    producto.getCodigo(), ANCHO_CODIGO_PX, ALTO_CODIGO_PX);
            if (imagen != null) {
                try {
                    Rect destino = new Rect(izquierda, arribaCodigo,
                            izquierda + anchoUtil, arribaCodigo + altoCodigo);
                    lienzo.drawBitmap(imagen, null, destino, pinceles.imagen);
                } finally {
                    imagen.recycle();
                }
            }
        }

        // El codigo tambien en texto: si el escaner falla, se teclea.
        lienzo.drawText(producto.getCodigo(), x + ancho / 2f,
                y + alto - margenInterno + 2, pinceles.codigo);
    }

    /** Pinceles reutilizados en todas las etiquetas; crearlos por celda es caro. */
    private static final class Pinceles {

        final TextPaint nombre = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final TextPaint precio = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final TextPaint codigo = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final Paint marco = new Paint();
        final Paint imagen = new Paint(Paint.FILTER_BITMAP_FLAG);

        Pinceles() {
            // Todo en negro sobre blanco: la etiqueta se imprime, no se mira en
            // pantalla, y el tema oscuro de la app aqui no pinta nada.
            nombre.setColor(Color.BLACK);
            nombre.setTextSize(11f);
            nombre.setFakeBoldText(true);

            precio.setColor(Color.BLACK);
            precio.setTextSize(13f);
            precio.setFakeBoldText(true);
            precio.setTextAlign(Paint.Align.RIGHT);

            codigo.setColor(Color.BLACK);
            codigo.setTextSize(9f);
            codigo.setTextAlign(Paint.Align.CENTER);

            marco.setStyle(Paint.Style.STROKE);
            marco.setStrokeWidth(0.5f);
            marco.setColor(Color.LTGRAY);
        }
    }

    /** Cuántas etiquetas entran en una hoja. */
    public static int porPagina() {
        return COLUMNAS * FILAS;
    }
}
