package br.com.farmaciasaoluis.anvisa.importacao;

import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.aliquota;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.chave;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.limpo;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.numero;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.sim;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Textos;

/**
 * Lê a lista de preços da CMED (.xlsx, publicada todo mês pela ANVISA): o PF por alíquota de ICMS e, na lista PMC, o preço
 * máximo ao consumidor. A lista PMVG (venda ao governo) não traz PMC.
 */
final class ListaDaCmed implements LeitorDeXlsx.Linhas {

    private static final Pattern PUBLICADA = Pattern.compile("Publicada em (\\d{2}/\\d{2}/\\d{4})", Pattern.CASE_INSENSITIVE);

    /** O que a lista traz: uma linha por apresentação (com os nomes das colunas do banco) e a data de publicação. */
    record Conteudo(List<Map<String, Object>> linhas, String publicadaEm, boolean temPmc) {
    }

    private final BigDecimal taxa;
    private final String rotulo;
    private final List<Map<String, Object>> linhas = new ArrayList<>();
    private final Set<String> vistos = new HashSet<>();
    private String publicadaEm;
    /** Nome da coluna → posição. null enquanto o cabeçalho da aba não aparece. */
    private Map<String, Integer> colunas;

    private ListaDaCmed(BigDecimal taxa) {
        this.taxa = taxa;
        this.rotulo = aliquota(taxa);
    }

    /** taxa: a alíquota de ICMS, que escolhe as colunas de PF e PMC. */
    static Conteudo ler(byte[] arquivo, BigDecimal taxa) {
        ListaDaCmed lista = new ListaDaCmed(taxa);
        LeitorDeXlsx.ler(arquivo, lista);
        if (lista.linhas.isEmpty()) {
            throw new ApiException("Não encontrei a lista de preços nesta planilha. Use o arquivo .xlsx publicado pela CMED (com a coluna \"CÓDIGO GGREM\").");
        }
        if (lista.linhas.stream().allMatch(linha -> linha.get("pf") == null)) {
            throw new ApiException("A planilha não tem a coluna \"PF " + lista.rotulo + " %\". Confira a alíquota de ICMS escolhida.");
        }
        return new Conteudo(lista.linhas, lista.publicadaEm, lista.linhas.stream().anyMatch(linha -> linha.get("pmc") != null));
    }

    @Override
    public void novaAba() {
        colunas = null;
    }

    @Override
    public void linha(List<Object> valores) {
        if (colunas == null) procurarCabecalho(valores);
        else lerApresentacao(valores);
    }

    /** Antes do cabeçalho: procura a data de publicação e a linha com "CÓDIGO GGREM". */
    private void procurarCabecalho(List<Object> valores) {
        String primeira = limpo(valores.isEmpty() ? null : valores.getFirst());
        Matcher publicada = PUBLICADA.matcher(primeira == null ? "" : primeira);
        if (publicada.find()) publicadaEm = publicada.group(1);
        if (valores.stream().noneMatch(valor -> "CODIGOGGREM".equals(chave(valor)))) return;
        colunas = new LinkedHashMap<>();
        for (int i = 0; i < valores.size(); i++) colunas.put(chave(valores.get(i)), i);
    }

    private void lerApresentacao(List<Object> valores) {
        String ggrem = limpo(celula(valores, "CÓDIGO GGREM"));
        String produto = limpo(celula(valores, "PRODUTO"));
        if (ggrem == null || produto == null || !vistos.add(ggrem)) return;
        String registro = Textos.somenteNumeros(limpo(celula(valores, "REGISTRO")));
        String substancia = limpo(celula(valores, "SUBSTÂNCIA"));
        String tarja = limpo(celula(valores, "TARJA"));
        Map<String, Object> linha = new LinkedHashMap<>();
        linha.put("ggrem", ggrem);
        linha.put("ean1", ean(valores, "EAN 1"));
        linha.put("ean2", ean(valores, "EAN 2"));
        linha.put("ean3", ean(valores, "EAN 3"));
        linha.put("registration", registro);
        linha.put("product_registration", registro != null && registro.length() >= 9 ? registro.substring(0, 9) : registro);
        linha.put("product_name", produto);
        linha.put("presentation", limpo(celula(valores, "APRESENTAÇÃO")));
        linha.put("substance", substancia == null ? null : substancia.replaceAll("\\s*;\\s*", " + "));
        linha.put("laboratory", limpo(celula(valores, "LABORATÓRIO")));
        linha.put("laboratory_cnpj", Textos.somenteNumeros(limpo(celula(valores, "CNPJ"))));
        linha.put("therapeutic_class", limpo(celula(valores, "CLASSE TERAPÊUTICA")));
        linha.put("product_type", limpo(celula(valores, "TIPO DE PRODUTO (STATUS DO PRODUTO)")));
        linha.put("price_regime", limpo(celula(valores, "REGIME DE PREÇO")));
        linha.put("pf_without_tax", numero(celula(valores, "PF Sem Impostos")));
        linha.put("pf", preco(valores, "PF"));
        linha.put("pmc", preco(valores, "PMC"));
        linha.put("icms_rate", taxa);
        linha.put("icms_exempt", sim(celula(valores, "ICMS 0%")));
        linha.put("hospital_only", sim(celula(valores, "RESTRIÇÃO HOSPITALAR")));
        linha.put("tarja", tarja == null ? null : limpo(tarja.replaceFirst("\\(\\*\\)", "")));
        linha.put("marketed_last_year", comercializado(valores));
        linhas.add(linha);
    }

    private Object celula(List<Object> valores, String coluna) {
        Integer i = colunas.get(chave(coluna));
        return i == null || i >= valores.size() ? null : valores.get(i);
    }

    /** PF ou PMC na alíquota escolhida: a coluna se chama "PF 20 %" ou "PF 20%" (chave() já ignora os espaços). */
    private BigDecimal preco(List<Object> valores, String tipo) {
        return numero(celula(valores, tipo + " " + rotulo + "%"));
    }

    private String ean(List<Object> valores, String coluna) {
        String numeros = Textos.somenteNumeros(limpo(celula(valores, coluna)));
        return numeros != null && numeros.matches("^\\d{8,14}$") ? numeros : null;
    }

    /** A coluna leva o ano no nome ("COMERCIALIZAÇÃO 2025"); null quando a lista não a tem. */
    private Boolean comercializado(List<Object> valores) {
        return colunas.entrySet().stream().filter(coluna -> coluna.getKey().startsWith(chave("COMERCIALIZAÇÃO"))).findFirst()
            .map(coluna -> sim(coluna.getValue() >= valores.size() ? null : valores.get(coluna.getValue()))).orElse(null);
    }
}
