package araiza.david.tuinventariomovil.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Exporta el inventario a un libro de Excel (.xlsx).
 *
 * Un .xlsx es un ZIP con varios XML, asi que se genera a mano en lugar de arrastrar
 * Apache POI, que ocuparia varias veces el tamano de toda la app.
 *
 * La imagen no se incluye a proposito: son cientos de KB por producto y el objetivo
 * del archivo es trabajar con los datos en una hoja de calculo.
 */
public final class ExportadorExcel {

    private static final String AUTORIDAD_FICHEROS =
            "araiza.david.tuinventariomovil.fileprovider";

    private static final String MIME =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final String[] CABECERAS =
            {"Id", "Nombre", "Código", "Precio", "Stock", "Valor en existencias", "Descripción"};

    /** Indices de estilo declarados en {@link #estilos()}. */
    private static final int ESTILO_NORMAL = 0;
    private static final int ESTILO_CABECERA = 1;
    private static final int ESTILO_MONEDA = 2;
    private static final int ESTILO_TOTAL = 3;
    private static final int ESTILO_TOTAL_MONEDA = 4;

    private ExportadorExcel() {
    }

    public interface Resultado {
        void alTerminar(@Nullable Uri archivo, @Nullable String error);
    }

    /** Genera el libro en segundo plano y devuelve su Uri en el hilo principal. */
    public static void exportarAsync(@NonNull Context context,
                                     @NonNull List<Producto> productos,
                                     @NonNull Resultado resultado) {
        Context app = context.getApplicationContext();
        AppExecutors.enSegundoPlano(() -> {
            try {
                Uri uri = escribir(app, productos);
                AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(uri, null));
            } catch (IOException | IllegalArgumentException e) {
                AppExecutors.enHiloPrincipal(() -> resultado.alTerminar(null, e.getMessage()));
            }
        });
    }

    private static Uri escribir(Context context, List<Producto> productos) throws IOException {
        File carpeta = new File(context.getFilesDir(), "exportes");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de exportes");
        }

        // Solo se conserva el ultimo export: los anteriores ya se compartieron.
        File[] previos = carpeta.listFiles();
        if (previos != null) {
            for (File viejo : previos) {
                //noinspection ResultOfMethodCallIgnored
                viejo.delete();
            }
        }

        String marca = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        File archivo = new File(carpeta, "inventario_" + marca + ".xlsx");

        try (OutputStream salida = new FileOutputStream(archivo)) {
            escribirLibro(salida, productos);
        }

        return FileProvider.getUriForFile(context, AUTORIDAD_FICHEROS, archivo);
    }

    /**
     * Empaqueta el libro completo. Visible para pruebas: no depende de Android, asi
     * que el .xlsx resultante se puede validar sin dispositivo.
     */
    static void escribirLibro(OutputStream salida, List<Producto> productos)
            throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(salida)) {
            anadir(zip, "[Content_Types].xml", contentTypes());
            anadir(zip, "_rels/.rels", relacionesRaiz());
            anadir(zip, "xl/workbook.xml", libro());
            anadir(zip, "xl/_rels/workbook.xml.rels", relacionesLibro());
            anadir(zip, "xl/styles.xml", estilos());
            anadir(zip, "xl/worksheets/sheet1.xml", hoja(productos));
        }
    }

    private static void anadir(ZipOutputStream zip, String ruta, String contenido)
            throws IOException {
        zip.putNextEntry(new ZipEntry(ruta));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    // ------------------------------------------------------------ partes fijas

    private static String contentTypes() {
        return cabeceraXml()
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                + "</Types>";
    }

    private static String relacionesRaiz() {
        return cabeceraXml()
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private static String libro() {
        return cabeceraXml()
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\""
                + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"Inventario\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private static String relacionesLibro() {
        return cabeceraXml()
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "</Relationships>";
    }

    /** Cabecera azul de marca, formato de moneda y fila de totales en negrita. */
    private static String estilos() {
        return cabeceraXml()
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<numFmts count=\"1\">"
                + "<numFmt numFmtId=\"164\" formatCode=\"&quot;$&quot;#,##0.00\"/>"
                + "</numFmts>"
                + "<fonts count=\"3\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "</fonts>"
                + "<fills count=\"3\">"
                + "<fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\">"
                + "<fgColor rgb=\"FF1976D2\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "</fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"5\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
                + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                + "<xf numFmtId=\"164\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\"/>"
                + "</cellXfs>"
                + "</styleSheet>";
    }

    // ----------------------------------------------------------------- la hoja

    // Visible para pruebas: genera el XML de la hoja sin tocar Android.
    static String hoja(List<Producto> productos) {
        StringBuilder sb = new StringBuilder(2048 + productos.size() * 256);
        int ultimaFilaDatos = productos.size() + 1;

        sb.append(cabeceraXml())
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                // Fija la cabecera al hacer scroll.
                .append("<sheetViews><sheetView workbookViewId=\"0\">")
                .append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
                .append("</sheetView></sheetViews>")
                .append("<cols>")
                .append("<col min=\"1\" max=\"1\" width=\"6\" customWidth=\"1\"/>")
                .append("<col min=\"2\" max=\"2\" width=\"34\" customWidth=\"1\"/>")
                .append("<col min=\"3\" max=\"3\" width=\"18\" customWidth=\"1\"/>")
                .append("<col min=\"4\" max=\"4\" width=\"12\" customWidth=\"1\"/>")
                .append("<col min=\"5\" max=\"5\" width=\"9\" customWidth=\"1\"/>")
                .append("<col min=\"6\" max=\"6\" width=\"20\" customWidth=\"1\"/>")
                .append("<col min=\"7\" max=\"7\" width=\"46\" customWidth=\"1\"/>")
                .append("</cols>")
                .append("<sheetData>");

        // Fila 1: cabeceras
        sb.append("<row r=\"1\">");
        for (int col = 0; col < CABECERAS.length; col++) {
            celdaTexto(sb, col, 1, CABECERAS[col], ESTILO_CABECERA);
        }
        sb.append("</row>");

        int fila = 2;
        for (Producto p : productos) {
            sb.append("<row r=\"").append(fila).append("\">");
            celdaNumero(sb, 0, fila, p.getId() != null ? p.getId() : 0, ESTILO_NORMAL);
            celdaTexto(sb, 1, fila, p.getNombre(), ESTILO_NORMAL);
            celdaTexto(sb, 2, fila, p.getCodigo(), ESTILO_NORMAL);
            celdaNumero(sb, 3, fila, p.getPrecio(), ESTILO_MONEDA);
            celdaNumero(sb, 4, fila, p.getStock(), ESTILO_NORMAL);
            // El valor se deja como formula para que siga cuadrando si se edita
            // el precio o el stock dentro de Excel.
            celdaFormula(sb, 5, fila, "D" + fila + "*E" + fila, ESTILO_MONEDA);
            celdaTexto(sb, 6, fila, p.getDescripcion(), ESTILO_NORMAL);
            sb.append("</row>");
            fila++;
        }

        if (!productos.isEmpty()) {
            sb.append("<row r=\"").append(fila).append("\">");
            celdaTexto(sb, 1, fila, "TOTAL", ESTILO_TOTAL);
            celdaFormula(sb, 4, fila, "SUM(E2:E" + ultimaFilaDatos + ")", ESTILO_TOTAL);
            celdaFormula(sb, 5, fila, "SUM(F2:F" + ultimaFilaDatos + ")", ESTILO_TOTAL_MONEDA);
            sb.append("</row>");
        }

        sb.append("</sheetData>");
        // El autofiltro va despues de sheetData segun el esquema de OOXML.
        sb.append("<autoFilter ref=\"A1:G").append(ultimaFilaDatos).append("\"/>");
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static void celdaTexto(StringBuilder sb, int columna, int fila, String valor,
                                   int estilo) {
        if (valor == null || valor.isEmpty()) return;
        sb.append("<c r=\"").append(referencia(columna, fila)).append('"');
        estiloSiHaceFalta(sb, estilo);
        sb.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                .append(escapar(valor))
                .append("</t></is></c>");
    }

    private static void celdaNumero(StringBuilder sb, int columna, int fila, double valor,
                                    int estilo) {
        sb.append("<c r=\"").append(referencia(columna, fila)).append('"');
        estiloSiHaceFalta(sb, estilo);
        sb.append("><v>").append(numero(valor)).append("</v></c>");
    }

    private static void celdaFormula(StringBuilder sb, int columna, int fila, String formula,
                                     int estilo) {
        sb.append("<c r=\"").append(referencia(columna, fila)).append('"');
        estiloSiHaceFalta(sb, estilo);
        sb.append("><f>").append(formula).append("</f></c>");
    }

    private static void estiloSiHaceFalta(StringBuilder sb, int estilo) {
        if (estilo != ESTILO_NORMAL) {
            sb.append(" s=\"").append(estilo).append('"');
        }
    }

    private static String numero(double valor) {
        if (valor == Math.rint(valor) && !Double.isInfinite(valor)) {
            return String.valueOf((long) valor);
        }
        return String.format(Locale.US, "%.2f", valor);
    }

    /** Convierte (0,1) en "A1", (26,1) en "AA1"... */
    static String referencia(int columna, int fila) {
        StringBuilder letras = new StringBuilder();
        int n = columna;
        do {
            letras.insert(0, (char) ('A' + (n % 26)));
            n = n / 26 - 1;
        } while (n >= 0);
        return letras.append(fila).toString();
    }

    static String escapar(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                default:
                    // Los caracteres de control rompen el XML: Excel rechaza el libro.
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    private static String cabeceraXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    }

    public static Intent intentDeCompartir(@NonNull Uri archivo, @NonNull String asunto) {
        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType(MIME);
        envio.putExtra(Intent.EXTRA_STREAM, archivo);
        envio.putExtra(Intent.EXTRA_SUBJECT, asunto);
        envio.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return envio;
    }
}
