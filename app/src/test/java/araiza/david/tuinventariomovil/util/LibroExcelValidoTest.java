package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Genera un libro completo y lo abre como lo haria Excel: descomprimiendo el ZIP y
 * parseando cada XML. Si algo de esto falla, Excel muestra "formato no valido" sin
 * dar mas pistas, asi que el error se detecta aqui.
 */
public class LibroExcelValidoTest {

    private static Map<String, String> partes;

    @BeforeClass
    public static void generarLibro() throws IOException {
        List<Producto> productos = Arrays.asList(
                new Producto(1, "Tuercas & tornillos", 12.5, 4, "Caja de 100", "750123", false, false, "", ""),
                new Producto(2, "Cable <USB-C>", 199.99, 0, "Trenzado \"reforzado\"", "750124", false, false, "", ""),
                new Producto(3, "Cinta métrica", 89.0, 12, "5 m", "750125", false, false, "", ""));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ExportadorExcel.escribirLibro(bytes, productos);
        partes = descomprimir(bytes.toByteArray());
    }

    private static Map<String, String> descomprimir(byte[] datos) throws IOException {
        Map<String, String> contenido = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(datos))) {
            ZipEntry entrada;
            while ((entrada = zip.getNextEntry()) != null) {
                ByteArrayOutputStream salida = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int leidos;
                while ((leidos = zip.read(buffer)) > 0) {
                    salida.write(buffer, 0, leidos);
                }
                contenido.put(entrada.getName(), salida.toString("UTF-8"));
            }
        }
        return contenido;
    }

    @Test
    public void elLibroContieneLasSeisPartesQueExcelEspera() {
        assertTrue(partes.containsKey("[Content_Types].xml"));
        assertTrue(partes.containsKey("_rels/.rels"));
        assertTrue(partes.containsKey("xl/workbook.xml"));
        assertTrue(partes.containsKey("xl/_rels/workbook.xml.rels"));
        assertTrue(partes.containsKey("xl/styles.xml"));
        assertTrue(partes.containsKey("xl/worksheets/sheet1.xml"));
        assertEquals(6, partes.size());
    }

    @Test
    public void todaLaParteXmlEstaBienFormada() throws Exception {
        DocumentBuilder parser = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        for (Map.Entry<String, String> parte : partes.entrySet()) {
            Document documento = parser.parse(
                    new ByteArrayInputStream(parte.getValue().getBytes("UTF-8")));
            assertNotNull("XML ilegible en " + parte.getKey(), documento.getDocumentElement());
        }
    }

    @Test
    public void losDatosDelInventarioLleganALaHoja() throws Exception {
        DocumentBuilder parser = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document hoja = parser.parse(new ByteArrayInputStream(
                partes.get("xl/worksheets/sheet1.xml").getBytes("UTF-8")));

        // 1 cabecera + 3 productos + 1 fila de totales
        assertEquals(5, hoja.getElementsByTagName("row").getLength());

        String texto = hoja.getDocumentElement().getTextContent();
        assertTrue(texto.contains("Tuercas & tornillos"));
        assertTrue(texto.contains("Cable <USB-C>"));
        assertTrue(texto.contains("Trenzado \"reforzado\""));
    }

    @Test
    public void lasReferenciasDeCadaFilaSonCorrelativas() throws Exception {
        DocumentBuilder parser = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document hoja = parser.parse(new ByteArrayInputStream(
                partes.get("xl/worksheets/sheet1.xml").getBytes("UTF-8")));

        org.w3c.dom.NodeList filas = hoja.getElementsByTagName("row");
        for (int i = 0; i < filas.getLength(); i++) {
            String r = filas.item(i).getAttributes().getNamedItem("r").getNodeValue();
            assertEquals(String.valueOf(i + 1), r);
        }
    }

    @Test
    public void laHojaSeLlamaInventario() {
        assertTrue(partes.get("xl/workbook.xml").contains("name=\"Inventario\""));
    }
}
