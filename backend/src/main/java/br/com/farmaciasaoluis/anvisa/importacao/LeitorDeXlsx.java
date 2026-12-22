package br.com.farmaciasaoluis.anvisa.importacao;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.xml.parsers.SAXParserFactory;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

import br.com.farmaciasaoluis.comum.erro.ApiException;

/**
 * Lê planilhas .xlsx grandes linha a linha, sem carregar tudo na memória (a lista da CMED tem dezenas de milhares de linhas).
 * Cada linha vem como lista de valores por coluna (A = posição 0), com null nas células vazias: texto (String),
 * número (BigDecimal) ou verdadeiro/falso (Boolean).
 */
final class LeitorDeXlsx {

    private static final Logger log = LoggerFactory.getLogger(LeitorDeXlsx.class);

    private LeitorDeXlsx() {
    }

    /** Quem recebe o que foi lido, na ordem do arquivo. */
    interface Linhas {
        void novaAba();

        void linha(List<Object> valores);
    }

    /** Um .xlsx é um arquivo zip. */
    static boolean reconhece(byte[] arquivo) {
        return arquivo.length > 1 && arquivo[0] == 'P' && arquivo[1] == 'K';
    }

    static void ler(byte[] arquivo, Linhas destino) {
        try (OPCPackage pacote = OPCPackage.open(new ByteArrayInputStream(arquivo))) {
            ReadOnlySharedStringsTable textos = new ReadOnlySharedStringsTable(pacote, false);
            XSSFReader.SheetIterator abas = (XSSFReader.SheetIterator) new XSSFReader(pacote).getSheetsData();
            SAXParserFactory leitores = SAXParserFactory.newInstance();
            leitores.setNamespaceAware(true);
            leitores.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            while (abas.hasNext()) {
                try (InputStream aba = abas.next()) {
                    destino.novaAba();
                    leitores.newSAXParser().parse(new InputSource(aba), new XmlDaAba(textos, destino::linha));
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            // O POI e o leitor de XML têm dezenas de exceções para arquivo estragado; para a pessoa o motivo é um só.
            log.warn("Planilha que não deu para ler", e);
            throw new ApiException("Não foi possível ler a planilha. Confira se o arquivo é um .xlsx válido.");
        }
    }

    /** Interpreta o XML de uma planilha: células por linha, com o tipo de cada uma. */
    private static final class XmlDaAba extends DefaultHandler {

        private final ReadOnlySharedStringsTable strings;
        private final Consumer<List<Object>> aoLerLinha;
        private List<Object> current;
        private String cellType;
        private int column;
        private final StringBuilder text = new StringBuilder();
        private boolean inValue;
        private boolean inInline;

        XmlDaAba(ReadOnlySharedStringsTable strings, Consumer<List<Object>> aoLerLinha) {
            this.strings = strings;
            this.aoLerLinha = aoLerLinha;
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
                    if (current != null && current.stream().anyMatch(v -> v != null)) aoLerLinha.accept(current);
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
}
