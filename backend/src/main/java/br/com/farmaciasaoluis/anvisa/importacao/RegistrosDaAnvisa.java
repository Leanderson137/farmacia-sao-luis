package br.com.farmaciasaoluis.anvisa.importacao;

import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.chave;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.farmaciasaoluis.anvisa.TextosDaTabela;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Textos;

/** Lê os dados abertos de registro de medicamentos da ANVISA (.csv, separado por ";", em Latin-1). */
final class RegistrosDaAnvisa {

    private static final Pattern LISTA_DE_CONTROLE = Pattern.compile("lista\\s*([abc])\\s*(\\d)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DATA = Pattern.compile("^(\\d{2})/(\\d{2})/(\\d{4})$");
    private static final Pattern VENCIMENTO = Pattern.compile("^(\\d{2})(\\d{4})$");

    /** Um registro pronto para o banco e a data do processo, que decide entre registros repetidos. */
    private record Registro(Map<String, Object> linha, String finalizadoEm) {
        boolean ativo() {
            return "Ativo".equals(linha.get("status"));
        }
    }

    private final List<String> cabecalho;
    private final Map<String, Registro> porNumero = new LinkedHashMap<>();

    private RegistrosDaAnvisa(List<String> cabecalho) {
        this.cabecalho = cabecalho;
    }

    /** Se o começo do arquivo é o deste CSV. */
    static boolean reconhece(byte[] arquivo) {
        String inicio = new String(arquivo, 0, Math.min(4000, arquivo.length), StandardCharsets.ISO_8859_1);
        return inicio.toUpperCase(Locale.ROOT).contains("NUMERO_REGISTRO_PRODUTO");
    }

    /** Uma linha por registro, com os nomes das colunas do banco. */
    static List<Map<String, Object>> ler(byte[] arquivo) {
        String[] linhas = texto(arquivo).split("\\r?\\n", -1);
        RegistrosDaAnvisa registros = new RegistrosDaAnvisa(campos(linhas[0], ';').stream().map(TextosDaTabela::chave).toList());
        for (String obrigatoria : List.of("NUMERO_REGISTRO_PRODUTO", "NOME_PRODUTO", "SITUACAO_REGISTRO")) {
            if (!registros.cabecalho.contains(chave(obrigatoria))) {
                throw new ApiException("Este CSV não é o arquivo de dados abertos de medicamentos da ANVISA (faltam as colunas de registro).");
            }
        }
        for (int n = 1; n < linhas.length; n++) {
            if (!Textos.aparar(linhas[n]).isEmpty()) registros.incluir(campos(linhas[n], ';'));
        }
        if (registros.porNumero.isEmpty()) throw new ApiException("Nenhum registro encontrado no arquivo.");
        return registros.porNumero.values().stream().map(Registro::linha).toList();
    }

    /** O arquivo da ANVISA vem em Latin-1; se vier em UTF-8 (com a marca no começo), respeita. */
    private static String texto(byte[] arquivo) {
        boolean utf8 = arquivo.length >= 3 && (arquivo[0] & 0xff) == 0xef && (arquivo[1] & 0xff) == 0xbb && (arquivo[2] & 0xff) == 0xbf;
        return utf8 ? new String(arquivo, 3, arquivo.length - 3, StandardCharsets.UTF_8) : new String(arquivo, StandardCharsets.ISO_8859_1);
    }

    /** O arquivo repete registros: fica o ativo e, entre iguais, o processo mais recente. */
    private void incluir(List<String> campos) {
        String numero = Textos.somenteNumeros(campo(campos, "NUMERO_REGISTRO_PRODUTO"));
        if (numero == null) return;
        Registro novo = new Registro(linha(campos, numero), dataComparavel(campo(campos, "DATA_FINALIZACAO_PROCESSO")));
        Registro anterior = porNumero.get(numero);
        if (anterior != null) {
            if (anterior.ativo() && !novo.ativo()) return;
            if (anterior.ativo() == novo.ativo() && anterior.finalizadoEm().compareTo(novo.finalizadoEm()) >= 0) return;
        }
        porNumero.put(numero, novo);
    }

    private Map<String, Object> linha(List<String> campos, String numero) {
        String principioAtivo = campo(campos, "PRINCIPIO_ATIVO");
        String produto = campo(campos, "NOME_PRODUTO");
        Matcher vencimento = VENCIMENTO.matcher(campo(campos, "DATA_VENCIMENTO_REGISTRO"));
        Map<String, Object> linha = new LinkedHashMap<>();
        linha.put("registration", numero);
        linha.put("product_name", produto.isEmpty() ? "(sem nome)" : produto);
        linha.put("regulatory_category", nuloSeVazio(campo(campos, "CATEGORIA_REGULATORIA")));
        linha.put("therapeutic_class", nuloSeVazio(campo(campos, "CLASSE_TERAPEUTICA")));
        // Vem como "12345678000190 - LABORATÓRIO": fica só o nome.
        linha.put("holder", nuloSeVazio(campo(campos, "EMPRESA_DETENTORA_REGISTRO").replaceFirst("^\\d{14}\\s*-\\s*", "")));
        linha.put("active_ingredient", nuloSeVazio(principioAtivo));
        linha.put("status", nuloSeVazio(campo(campos, "SITUACAO_REGISTRO")));
        linha.put("expires_on", vencimento.matches() ? vencimento.group(1) + "/" + vencimento.group(2) : null);
        linha.put("control_list", listaDeControle(principioAtivo));
        return linha;
    }

    private String campo(List<String> campos, String coluna) {
        int i = cabecalho.indexOf(chave(coluna));
        return i >= 0 && i < campos.size() ? Textos.aparar(campos.get(i)) : "";
    }

    /** Divide uma linha CSV respeitando aspas. */
    static List<String> campos(String linha, char separador) {
        List<String> campos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (entreAspas) {
                if (c == '"' && i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                    atual.append('"');
                    i++;
                } else if (c == '"') {
                    entreAspas = false;
                } else {
                    atual.append(c);
                }
            } else if (c == '"') {
                entreAspas = true;
            } else if (c == separador) {
                campos.add(atual.toString());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        campos.add(atual.toString());
        return campos;
    }

    /** "... LISTA B 1 ..." no princípio ativo → "B1". */
    static String listaDeControle(String principioAtivo) {
        Matcher m = LISTA_DE_CONTROLE.matcher(principioAtivo);
        return m.find() ? (m.group(1) + m.group(2)).toUpperCase(Locale.ROOT) : null;
    }

    /** "31/12/2024" → "20241231", para comparar datas como texto. */
    static String dataComparavel(String valor) {
        Matcher m = DATA.matcher(valor);
        return m.matches() ? m.group(3) + m.group(2) + m.group(1) : "";
    }

    private static String nuloSeVazio(String texto) {
        return texto.isEmpty() ? null : texto;
    }
}
