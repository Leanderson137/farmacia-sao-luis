package br.com.farmaciasaoluis.anvisa.importacao;

import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.aliquota;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.chave;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.limpo;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.numero;
import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.sim;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.anvisa.importacao.dto.ImportacaoResponse;
import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.comum.util.Textos;
import tools.jackson.databind.json.JsonMapper;

/**
 * Importação das tabelas públicas de referência:
 * <ul>
 *   <li>Lista de preços da CMED (.xlsx, publicada mensalmente pela ANVISA): PF por alíquota de ICMS e,
 *       na lista PMC, o preço máximo ao consumidor. A lista PMVG (venda ao governo) não traz PMC.</li>
 *   <li>Dados abertos de registro de medicamentos da ANVISA (.csv, separado por ";", em Latin-1).</li>
 * </ul>
 * Cada importação substitui a tabela correspondente inteira.
 */
@Service
class ImportacaoService {

    private static final double ALIQUOTA_PADRAO = 20; // Ceará, desde 01/01/2024 (Lei 18.305/2023)
    private static final int LOTE = 2000;

    private final ImportacaoRepository repository;
    private final AuditoriaService auditoria;
    private final JsonMapper json;
    private final TransactionTemplate transacao;

    ImportacaoService(ImportacaoRepository repository, AuditoriaService auditoria, JsonMapper json, TransactionTemplate transacao) {
        this.transacao = transacao;
        this.repository = repository;
        this.auditoria = auditoria;
        this.json = json;
    }

    /**
     * Reconhece o arquivo pelo conteúdo: .xlsx (zip) é a lista da CMED; texto com cabeçalho de registro é o CSV da ANVISA.
     * A leitura do arquivo fica fora da transação; só a troca da tabela é feita de uma vez.
     */
    ImportacaoResponse importar(byte[] arquivo, String nomeDoArquivo, String aliquotaInformada, UUID usuarioId) {
        if (arquivo == null || arquivo.length == 0) throw new ApiException("Envie o arquivo.");
        double aliquota = aliquotaInformada == null || aliquotaInformada.isEmpty() ? ALIQUOTA_PADRAO : Numeros.de(aliquotaInformada.replaceFirst(",", "."));
        if (!Double.isFinite(aliquota) || aliquota < 0 || aliquota > 30) throw new ApiException("Alíquota de ICMS inválida.");
        String nome = nomeDoArquivo == null ? "" : nomeDoArquivo.length() > 200 ? nomeDoArquivo.substring(0, 200) : nomeDoArquivo;
        if (nome.isEmpty()) nome = "arquivo";
        if (Planilhas.isZip(arquivo)) return listaDePrecos(arquivo, nome, aliquota, usuarioId);
        String inicio = new String(arquivo, 0, Math.min(4000, arquivo.length), StandardCharsets.ISO_8859_1).toUpperCase(Locale.ROOT);
        if (inicio.contains("NUMERO_REGISTRO_PRODUTO")) return registros(arquivo, nome, usuarioId);
        throw new ApiException("Arquivo não reconhecido. Envie a lista de preços da CMED (.xlsx) ou os dados abertos de medicamentos da ANVISA (.csv).");
    }

    // ------------------------------------------------------------------ lista de preços da CMED (.xlsx)

    private ImportacaoResponse listaDePrecos(byte[] arquivo, String nome, double aliquota, UUID usuarioId) {
        List<Map<String, Object>> linhas = new ArrayList<>();
        Set<String> vistos = new HashSet<>();
        String[] publicadaEm = {null};
        boolean[] temPmc = {false};
        Pattern publicada = Pattern.compile("Publicada em (\\d{2}/\\d{2}/\\d{4})", Pattern.CASE_INSENSITIVE);
        String rotulo = aliquota(aliquota);
        Planilhas.stream(arquivo, new Planilhas.SheetHandler() {
            Map<String, Integer> colunas;

            @Override
            public void startSheet(String aba) {
                colunas = null;
            }

            @Override
            public void row(List<Object> valores) {
                if (colunas == null) {
                    // Antes do cabeçalho: procura a data de publicação e a linha com "CÓDIGO GGREM"
                    String primeira = limpo(valores.isEmpty() ? null : valores.get(0));
                    Matcher m = publicada.matcher(primeira == null ? "" : primeira);
                    if (m.find()) publicadaEm[0] = m.group(1);
                    if (valores.stream().anyMatch(v -> "CODIGOGGREM".equals(chave(v)))) {
                        colunas = new LinkedHashMap<>();
                        for (int i = 0; i < valores.size(); i++) colunas.put(chave(valores.get(i)), i);
                    }
                    return;
                }
                Function<String, Object> coluna = nomeDaColuna -> {
                    Integer i = colunas.get(chave(nomeDaColuna));
                    return i == null || i >= valores.size() ? null : valores.get(i);
                };
                String ggrem = limpo(coluna.apply("CÓDIGO GGREM"));
                String produto = limpo(coluna.apply("PRODUTO"));
                if (ggrem == null || produto == null || !vistos.add(ggrem)) return;
                String textoDoRegistro = limpo(coluna.apply("REGISTRO"));
                String registro = textoDoRegistro == null ? null : textoDoRegistro.replaceAll("\\D", "");
                if (registro != null && registro.isEmpty()) registro = null;
                Function<String, String> ean = nomeDaColuna -> {
                    String c = limpo(coluna.apply(nomeDaColuna));
                    String numeros = c == null ? "" : c.replaceAll("\\D", "");
                    return numeros.matches("^\\d{8,14}$") ? numeros : null;
                };
                Double pmc = numero(primeiro(coluna.apply("PMC " + rotulo + " %"), coluna.apply("PMC " + rotulo + "%")));
                if (pmc != null) temPmc[0] = true;
                String substancia = limpo(coluna.apply("SUBSTÂNCIA"));
                String cnpj = limpo(coluna.apply("CNPJ"));
                String cnpjNumeros = cnpj == null ? null : cnpj.replaceAll("\\D", "");
                String tarja = limpo(coluna.apply("TARJA"));
                Boolean comercializado = null;
                for (Map.Entry<String, Integer> c : colunas.entrySet()) {
                    if (c.getKey().startsWith(chave("COMERCIALIZAÇÃO"))) {
                        comercializado = sim(c.getValue() >= valores.size() ? null : valores.get(c.getValue()));
                        break;
                    }
                }
                Map<String, Object> linha = new LinkedHashMap<>();
                linha.put("ggrem", ggrem);
                linha.put("ean1", ean.apply("EAN 1"));
                linha.put("ean2", ean.apply("EAN 2"));
                linha.put("ean3", ean.apply("EAN 3"));
                linha.put("registration", registro);
                linha.put("product_registration", registro != null && registro.length() >= 9 ? registro.substring(0, 9) : registro);
                linha.put("product_name", produto);
                linha.put("presentation", limpo(coluna.apply("APRESENTAÇÃO")));
                linha.put("substance", substancia == null ? null : substancia.replaceAll("\\s*;\\s*", " + "));
                linha.put("laboratory", limpo(coluna.apply("LABORATÓRIO")));
                linha.put("laboratory_cnpj", cnpjNumeros == null || cnpjNumeros.isEmpty() ? null : cnpjNumeros);
                linha.put("therapeutic_class", limpo(coluna.apply("CLASSE TERAPÊUTICA")));
                linha.put("product_type", limpo(coluna.apply("TIPO DE PRODUTO (STATUS DO PRODUTO)")));
                linha.put("price_regime", limpo(coluna.apply("REGIME DE PREÇO")));
                linha.put("pf_without_tax", numero(coluna.apply("PF Sem Impostos")));
                linha.put("pf", numero(primeiro(coluna.apply("PF " + rotulo + " %"), coluna.apply("PF " + rotulo + "%"))));
                linha.put("pmc", pmc);
                linha.put("icms_rate", aliquota);
                linha.put("icms_exempt", sim(coluna.apply("ICMS 0%")));
                linha.put("hospital_only", sim(coluna.apply("RESTRIÇÃO HOSPITALAR")));
                linha.put("tarja", tarja == null ? null : limpo(tarja.replaceFirst("\\(\\*\\)", "")));
                linha.put("marketed_last_year", comercializado);
                linhas.add(linha);
            }
        });
        if (linhas.isEmpty()) {
            throw new ApiException("Não encontrei a lista de preços nesta planilha. Use o arquivo .xlsx publicado pela CMED (com a coluna \"CÓDIGO GGREM\").");
        }
        if (linhas.stream().allMatch(linha -> linha.get("pf") == null)) {
            throw new ApiException("A planilha não tem a coluna \"PF " + rotulo + " %\". Confira a alíquota de ICMS escolhida.");
        }
        transacao.executeWithoutResult(estado -> {
            repository.apagarListaDePrecos();
            emLotes(linhas, repository::inserirListaDePrecos);
            registrar("cmed_prices", nome, linhas.size(), publicadaEm[0], aliquota, usuarioId);
        });
        return new ImportacaoResponse.ListaDePrecos("cmed_prices", linhas.size(), publicadaEm[0], aliquota, temPmc[0]);
    }

    // ------------------------------------------------------------------ dados abertos de registro (.csv)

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
        Matcher m = Pattern.compile("lista\\s*([abc])\\s*(\\d)", Pattern.CASE_INSENSITIVE).matcher(principioAtivo);
        return m.find() ? (m.group(1) + m.group(2)).toUpperCase(Locale.ROOT) : null;
    }

    /** "31/12/2024" → "20241231", para comparar datas como texto. */
    static String dataComparavel(String valor) {
        Matcher m = Pattern.compile("^(\\d{2})/(\\d{2})/(\\d{4})$").matcher(valor);
        return m.matches() ? m.group(3) + m.group(2) + m.group(1) : "";
    }

    private ImportacaoResponse registros(byte[] arquivo, String nome, UUID usuarioId) {
        // O arquivo da ANVISA vem em Latin-1; se vier em UTF-8 (com BOM), respeita.
        boolean bom = arquivo.length >= 3 && (arquivo[0] & 0xff) == 0xef && (arquivo[1] & 0xff) == 0xbb && (arquivo[2] & 0xff) == 0xbf;
        String texto = bom ? new String(arquivo, 3, arquivo.length - 3, StandardCharsets.UTF_8) : new String(arquivo, StandardCharsets.ISO_8859_1);
        String[] linhasDoArquivo = texto.split("\\r?\\n", -1);
        List<String> cabecalho = campos(linhasDoArquivo.length > 0 ? linhasDoArquivo[0] : "", ';').stream()
            .map(br.com.farmaciasaoluis.anvisa.TextosDaTabela::chave).toList();
        for (String obrigatoria : List.of("NUMERO_REGISTRO_PRODUTO", "NOME_PRODUTO", "SITUACAO_REGISTRO")) {
            if (!cabecalho.contains(chave(obrigatoria))) {
                throw new ApiException("Este CSV não é o arquivo de dados abertos de medicamentos da ANVISA (faltam as colunas de registro).");
            }
        }
        record Registro(Map<String, Object> linha, String finalizado) {
        }
        Map<String, Registro> porRegistro = new LinkedHashMap<>();
        Pattern vencimento = Pattern.compile("^(\\d{2})(\\d{4})$");
        for (int n = 1; n < linhasDoArquivo.length; n++) {
            String linhaDoArquivo = linhasDoArquivo[n];
            if (Textos.aparar(linhaDoArquivo).isEmpty()) continue;
            List<String> campos = campos(linhaDoArquivo, ';');
            Function<String, String> campo = nomeDaColuna -> {
                int i = cabecalho.indexOf(chave(nomeDaColuna));
                return i >= 0 && i < campos.size() ? Textos.aparar(campos.get(i)) : "";
            };
            String registro = campo.apply("NUMERO_REGISTRO_PRODUTO").replaceAll("\\D", "");
            if (registro.isEmpty()) continue;
            String situacaoTexto = campo.apply("SITUACAO_REGISTRO");
            String situacao = situacaoTexto.isEmpty() ? null : situacaoTexto;
            String finalizado = dataComparavel(campo.apply("DATA_FINALIZACAO_PROCESSO"));
            Registro anterior = porRegistro.get(registro);
            // O arquivo repete registros: fica o ativo e, entre iguais, o processo mais recente.
            if (anterior != null) {
                boolean anteriorAtivo = "Ativo".equals(anterior.linha().get("status"));
                boolean ativo = "Ativo".equals(situacao);
                if (anteriorAtivo && !ativo) continue;
                if (anteriorAtivo == ativo && anterior.finalizado().compareTo(finalizado) >= 0) continue;
            }
            String principioAtivo = campo.apply("PRINCIPIO_ATIVO");
            Matcher vence = vencimento.matcher(campo.apply("DATA_VENCIMENTO_REGISTRO"));
            String detentora = campo.apply("EMPRESA_DETENTORA_REGISTRO").replaceFirst("^\\d{14}\\s*-\\s*", "");
            String produto = campo.apply("NOME_PRODUTO");
            String categoria = campo.apply("CATEGORIA_REGULATORIA");
            String classe = campo.apply("CLASSE_TERAPEUTICA");
            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("registration", registro);
            linha.put("product_name", produto.isEmpty() ? "(sem nome)" : produto);
            linha.put("regulatory_category", categoria.isEmpty() ? null : categoria);
            linha.put("therapeutic_class", classe.isEmpty() ? null : classe);
            linha.put("holder", detentora.isEmpty() ? null : detentora);
            linha.put("active_ingredient", principioAtivo.isEmpty() ? null : principioAtivo);
            linha.put("status", situacao);
            linha.put("expires_on", vence.matches() ? vence.group(1) + "/" + vence.group(2) : null);
            linha.put("control_list", listaDeControle(principioAtivo));
            porRegistro.put(registro, new Registro(linha, finalizado));
        }
        List<Map<String, Object>> linhas = porRegistro.values().stream().map(Registro::linha).toList();
        if (linhas.isEmpty()) throw new ApiException("Nenhum registro encontrado no arquivo.");
        transacao.executeWithoutResult(estado -> {
            repository.apagarRegistros();
            emLotes(linhas, repository::inserirRegistros);
            registrar("anvisa_registrations", nome, linhas.size(), null, null, usuarioId);
        });
        return new ImportacaoResponse.Registros("anvisa_registrations", linhas.size(),
            linhas.stream().filter(linha -> "Ativo".equals(linha.get("status"))).count());
    }

    // ------------------------------------------------------------------ comum

    private void emLotes(List<Map<String, Object>> linhas, Consumer<String> inserir) {
        for (int inicio = 0; inicio < linhas.size(); inicio += LOTE) {
            inserir.accept(json.writeValueAsString(linhas.subList(inicio, Math.min(inicio + LOTE, linhas.size()))));
        }
    }

    private void registrar(String tipo, String nome, int quantidade, String publicadaEm, Double aliquota, UUID usuarioId) {
        ImportacaoEntity importacao = repository.findById(tipo).orElseGet(ImportacaoEntity::new);
        importacao.setTipo(tipo);
        importacao.setArquivo(nome);
        importacao.setLinhas(quantidade);
        importacao.setPublicadaEm(publicadaEm);
        importacao.setAliquotaDeIcms(aliquota == null ? null : BigDecimal.valueOf(aliquota));
        importacao.setImportadaEm(OffsetDateTime.now());
        importacao.setImportadaPor(usuarioId);
        repository.saveAndFlush(importacao);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("kind", tipo);
        registro.put("fileName", nome);
        registro.put("rowCount", quantidade);
        registro.put("publishedAt", publicadaEm);
        registro.put("icmsRate", aliquota);
        auditoria.registrar(usuarioId, "import", "reference_table", null, null, registro);
    }

    private static Object primeiro(Object valor, Object alternativa) {
        return valor != null ? valor : alternativa;
    }
}
