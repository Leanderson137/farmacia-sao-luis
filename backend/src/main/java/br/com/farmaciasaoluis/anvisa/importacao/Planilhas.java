package br.com.farmaciasaoluis.anvisa.importacao;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

import br.com.farmaciasaoluis.comum.erro.ApiException;

/**
 * Leitura de planilhas .xlsx. Cada linha vem como lista de valores por coluna (A = posição 0), com
 * null nas células vazias: texto (String), número (BigDecimal), verdadeiro/falso (Boolean) e, na leitura completa,
 * datas (LocalDate) quando a célula está formatada como data.
 */
final class Planilhas {

    private Planilhas() {
    }

    public static boolean isZip(byte[] file) {
        return file.length > 1 && file[0] == 0x50 && file[1] == 0x4b;
    }

    // ------------------------------------------------------------------ leitura em fluxo (arquivos grandes)

    /** Uma planilha lida em fluxo: o nome e cada linha, na ordem do arquivo. */
    public interface SheetHandler {
        void startSheet(String name);

        void row(List<Object> values);
    }

    /** Lê um .xlsx grande linha a linha, sem carregar tudo na memória (a lista da CMED tem dezenas de milhares de linhas). */
    public static void stream(byte[] file, SheetHandler handler) {
        try (OPCPackage pkg = OPCPackage.open(new ByteArrayInputStream(file))) {
            XSSFReader reader = new XSSFReader(pkg);
            ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg, false);
            XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            while (sheets.hasNext()) {
                try (InputStream sheet = sheets.next()) {
                    handler.startSheet(sheets.getSheetName());
                    SAXParser parser = factory.newSAXParser();
                    parser.parse(new InputSource(sheet), new SheetXml(strings, handler::row));
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException("Não foi possível ler a planilha. Confira se o arquivo é um .xlsx válido.");
        }
    }

    /** Interpreta o XML de uma planilha: células por linha, com o tipo de cada uma. */
    private static final class SheetXml extends DefaultHandler {

        private final ReadOnlySharedStringsTable strings;
        private final Consumer<List<Object>> onRow;
        private List<Object> current;
        private String cellType;
        private int column;
        private final StringBuilder text = new StringBuilder();
        private boolean inValue;
        private boolean inInline;

        SheetXml(ReadOnlySharedStringsTable strings, Consumer<List<Object>> onRow) {
            this.strings = strings;
            this.onRow = onRow;
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes) {
            switch (localName) {
                case "row" -> current = new ArrayList<>();
                case "c" -> {
                    String ref = attributes.getValue("r");
                    column = ref != null ? new CellReference(ref).getCol() : (current == null ? 0 : current.size());
                    cellType = attributes.getValue("t");
                    text.setLength(0);
                }
                case "v" -> {
                    inValue = true;
                    text.setLength(0);
                }
                case "is" -> {
                    inInline = true;
                    text.setLength(0);
                }
                default -> {
                }
            }
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (inValue || inInline) text.append(ch, start, length);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            switch (localName) {
                case "v" -> {
                    inValue = false;
                    set(valueOf(text.toString()));
                }
                case "is" -> {
                    inInline = false;
                    set(text.toString());
                }
                case "row" -> {
                    if (current != null && current.stream().anyMatch(v -> v != null)) onRow.accept(current);
                    current = null;
                }
                default -> {
                }
            }
        }

        private Object valueOf(String raw) {
            if (cellType == null || "n".equals(cellType)) {
                try {
                    return new BigDecimal(raw.trim());
                } catch (NumberFormatException e) {
                    return raw;
                }
            }
            return switch (cellType) {
                case "s" -> strings.getItemAt(Integer.parseInt(raw.trim())).getString();
                case "b" -> "1".equals(raw);
                case "e" -> null;
                default -> raw;
            };
        }

        private void set(Object value) {
            if (current == null) return;
            while (current.size() <= column) current.add(null);
            current.set(column, value);
        }
    }

    // ------------------------------------------------------------------ leitura completa (planilhas pequenas)

    /** Uma planilha inteira: nome e linhas com algum valor. */
    public record Aba(String name, List<List<Object>> rows) {
    }

    public static List<Aba> read(byte[] file) {
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            List<Aba> out = new ArrayList<>();
            for (Sheet sheet : workbook) {
                List<List<Object>> rows = new ArrayList<>();
                for (Row row : sheet) {
                    List<Object> values = new ArrayList<>();
                    boolean any = false;
                    for (Iterator<Cell> it = row.cellIterator(); it.hasNext(); ) {
                        Cell cell = it.next();
                        Object value = value(cell, cell.getCellType());
                        while (values.size() <= cell.getColumnIndex()) values.add(null);
                        values.set(cell.getColumnIndex(), value);
                        if (value != null && !(value instanceof String s && s.isEmpty())) any = true;
                    }
                    if (any) rows.add(values);
                }
                out.add(new Aba(sheet.getSheetName(), rows));
            }
            return out;
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) throw api;
            throw new ApiException("Não foi possível ler a planilha. Confira se o arquivo é um .xlsx válido.");
        }
    }

    private static Object value(Cell cell, CellType type) {
        return switch (type) {
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                ? (Object) cell.getLocalDateTimeCellValue().toLocalDate()
                : (Object) cell.getNumericCellValue();
            case STRING -> cell.getStringCellValue();
            case BOOLEAN -> cell.getBooleanCellValue();
            case FORMULA -> value(cell, cell.getCachedFormulaResultType());
            default -> null;
        };
    }
}
