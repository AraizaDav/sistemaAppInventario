package araiza.david.tuinventariomovil.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import araiza.david.tuinventariomovil.data.model.Producto;

/**
 * Comprueba el XML de la hoja. Un error de escapado o de referencias hace que
 * Excel rechace el libro entero con un mensaje genérico, así que conviene
 * detectarlo aquí.
 */
public class ExportadorExcelTest {

    private static Producto producto(int id, String nombre, double precio, int stock) {
        return new Producto(id, nombre, precio, stock, "desc", "COD" + id, false, false, "", "");
    }

    @Test
    public void lasReferenciasDeCeldaSiguenLaNotacionDeExcel() {
        assertEquals("A1", ExportadorExcel.referencia(0, 1));
        assertEquals("B1", ExportadorExcel.referencia(1, 1));
        assertEquals("G10", ExportadorExcel.referencia(6, 10));
        assertEquals("Z1", ExportadorExcel.referencia(25, 1));
        assertEquals("AA1", ExportadorExcel.referencia(26, 1));
        assertEquals("AB2", ExportadorExcel.referencia(27, 2));
    }

    @Test
    public void seEscapanLosCaracteresQueRomperianElXml() {
        assertEquals("Tornillo &amp; tuerca", ExportadorExcel.escapar("Tornillo & tuerca"));
        assertEquals("&lt;etiqueta&gt;", ExportadorExcel.escapar("<etiqueta>"));
        assertEquals("&quot;comillas&quot;", ExportadorExcel.escapar("\"comillas\""));
    }

    @Test
    public void losCaracteresDeControlSeDescartan() {
        // Excel rechaza el libro completo si aparece un carácter de control.
        assertEquals("AB", ExportadorExcel.escapar("AB"));
    }

    @Test
    public void laHojaLlevaCabeceraDatosYFilaDeTotales() {
        List<Producto> productos = Arrays.asList(
                producto(1, "Cinta", 12.5, 4),
                producto(2, "Cuaderno", 30.0, 2));

        String xml = ExportadorExcel.hoja(productos);

        assertTrue(xml.startsWith("<?xml version=\"1.0\""));
        assertTrue(xml.contains("<t xml:space=\"preserve\">Nombre</t>"));
        assertTrue(xml.contains("<t xml:space=\"preserve\">Cinta</t>"));
        // El valor en existencias es una fórmula para que siga cuadrando al editar.
        assertTrue(xml.contains("<f>D2*E2</f>"));
        assertTrue(xml.contains("<f>SUM(E2:E3)</f>"));
        assertTrue(xml.contains("<t xml:space=\"preserve\">TOTAL</t>"));
        assertTrue(xml.contains("<autoFilter ref=\"A1:G3\"/>"));
        assertTrue(xml.endsWith("</worksheet>"));
    }

    @Test
    public void unNombreConAmpersandNoRompeElLibro() {
        String xml = ExportadorExcel.hoja(
                Collections.singletonList(producto(1, "Tuercas & tornillos", 1.0, 1)));
        assertTrue(xml.contains("Tuercas &amp; tornillos"));
        assertFalse(xml.contains("Tuercas & tornillos"));
    }

    @Test
    public void sinProductosNoSeEscribeFilaDeTotales() {
        String xml = ExportadorExcel.hoja(Collections.emptyList());
        assertFalse(xml.contains("TOTAL"));
        assertTrue(xml.contains("<sheetData>"));
    }

    @Test
    public void elAutofiltroCierraDespuesDeSheetData() {
        // El esquema OOXML exige ese orden; invertido, Excel no abre el archivo.
        String xml = ExportadorExcel.hoja(
                Collections.singletonList(producto(1, "Cinta", 1.0, 1)));
        assertTrue(xml.indexOf("</sheetData>") < xml.indexOf("<autoFilter"));
    }
}
