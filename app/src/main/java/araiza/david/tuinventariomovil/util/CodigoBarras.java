package araiza.david.tuinventariomovil.util;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.oned.EAN13Writer;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.EnumMap;
import java.util.Map;

/**
 * Dibuja el codigo de un producto para poder imprimirlo o leerlo desde otro
 * dispositivo.
 *
 * Se elige el formato segun el contenido: EAN-13 para los codigos de 13 digitos
 * habituales en comercio, Code 128 para el resto de codigos cortos y QR cuando el
 * texto no cabe en un codigo lineal.
 */
public final class CodigoBarras {

    private CodigoBarras() {
    }

    @Nullable
    public static Bitmap generar(@Nullable String contenido, int ancho, int alto) {
        if (contenido == null || contenido.trim().isEmpty()) return null;
        String texto = contenido.trim();

        Map<EncodeHintType, Object> pistas = new EnumMap<>(EncodeHintType.class);
        pistas.put(EncodeHintType.MARGIN, 2);

        try {
            BitMatrix matriz;
            if (esEan13(texto)) {
                matriz = new EAN13Writer().encode(texto, BarcodeFormat.EAN_13, ancho, alto, pistas);
            } else if (texto.length() <= 40) {
                matriz = new Code128Writer().encode(texto, BarcodeFormat.CODE_128, ancho, alto, pistas);
            } else {
                int lado = Math.min(ancho, alto);
                matriz = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, lado, lado, pistas);
            }
            return aBitmap(matriz);
        } catch (WriterException | IllegalArgumentException e) {
            // Un codigo que ZXing no sabe representar no es motivo para romper la
            // pantalla: simplemente no se muestra la imagen.
            return null;
        }
    }

    private static boolean esEan13(String texto) {
        if (texto.length() != 13) return false;
        for (int i = 0; i < texto.length(); i++) {
            if (!Character.isDigit(texto.charAt(i))) return false;
        }
        return true;
    }

    private static Bitmap aBitmap(BitMatrix matriz) {
        int ancho = matriz.getWidth();
        int alto = matriz.getHeight();
        int[] pixeles = new int[ancho * alto];

        for (int y = 0; y < alto; y++) {
            int fila = y * ancho;
            for (int x = 0; x < ancho; x++) {
                pixeles[fila + x] = matriz.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }

        Bitmap bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.RGB_565);
        bitmap.setPixels(pixeles, 0, ancho, 0, 0, ancho, alto);
        return bitmap;
    }
}
