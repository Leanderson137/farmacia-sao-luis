package br.com.farmaciasaoluis.anvisa.catalogo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.farmaciasaoluis.anvisa.TextosDaTabela;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoItemResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.RascunhoResponse;
import br.com.farmaciasaoluis.comum.util.Textos;

/**
 * Regras para montar o produto a partir da tabela da CMED: nome, concentração, tarja, receita,
 * lista de controle, avisos e a categoria da farmácia pela classe terapêutica.
 */
final class RascunhoProduto {

    private static final Pattern CONCENTRACAO = Pattern.compile(
        "^\\(?[\\d.,]+\\s*(?:MG|MCG|G|ML|UI|U|%|MEQ|MMOL)(?:/[\\d.,]*\\s*(?:ML|G|MG|L|DOSE|GOTA|GT|ACIONAMENTO))?"
            + "(?:\\s*\\+\\s*[\\d.,]+\\s*(?:MG|MCG|G|ML|UI|U|%)(?:/[\\d.,]*\\s*(?:ML|G|MG|L|DOSE|GOTA|GT))?)*\\)?",
        Pattern.CASE_INSENSITIVE);

    /** Classe terapêutica (EphMRA, usada pela CMED) → categoria da farmácia. A primeira que bater vale. */
    private static final String[][] CATEGORIAS = {
        {"^A10", "Diabetes"}, {"^A1[12]", "Vitaminas e suplementos"}, {"^A", "Gastrointestinais"},
        {"^B", "Sangue e coagulação"}, {"^C", "Cardiovasculares"}, {"^D", "Dermatológicos"},
        {"^G", "Geniturinários e hormônios sexuais"}, {"^H", "Hormônios"},
        {"^J1", "Antibióticos"}, {"^J", "Anti-infecciosos"}, {"^K", "Soluções hospitalares"},
        {"^L", "Oncológicos e imunológicos"}, {"^M1", "Anti-inflamatórios"}, {"^M", "Músculo-esquelético"},
        {"^N2B", "Analgésicos e antitérmicos"}, {"^N", "Sistema nervoso"}, {"^P", "Antiparasitários"},
        {"^R[15]", "Antigripais e descongestionantes"}, {"^R6", "Antialérgicos"}, {"^R", "Respiratórios"},
        {"^S", "Oftalmológicos e otológicos"}, {"^T", "Diagnóstico"}
    };

    private RascunhoProduto() {
    }

    /** Tarja do produto e o que ela exige: receita apresentada e/ou retida. */
    record Tarja(String tarja, boolean exigeReceita, boolean retemReceita) {
    }

    static Tarja tarja(String textoDaTabela) {
        String chave = TextosDaTabela.chave(textoDaTabela);
        if (chave.contains("PRETA")) return new Tarja("preta", true, true);
        if (chave.contains("SOBRESTRICAO")) return new Tarja("vermelha", true, true);
        if (chave.contains("VERMELHA")) return new Tarja("vermelha", true, false);
        if (chave.contains("SEMTARJA")) return new Tarja("sem_tarja", false, false);
        return new Tarja(null, false, false);
    }

    static String concentracao(String apresentacao) {
        if (apresentacao == null) return null;
        Matcher m = CONCENTRACAO.matcher(apresentacao);
        return m.find() ? Textos.aparar(m.group()) : null;
    }

    static String tipoDeMedicamento(String tipoDeProduto) {
        return switch (TextosDaTabela.chave(tipoDeProduto)) {
            case "GENERICO" -> "generico";
            case "SIMILAR" -> "similar";
            case "NOVO" -> "referencia";
            default -> null;
        };
    }

    /** A apresentação com os avisos e o rascunho do produto. ean: o código procurado (senão, o EAN 1). */
    static CatalogoResponse comRascunho(CatalogoItemResponse item, String ean) {
        Tarja tarja = tarja(item.tarja());
        // Antibacterianos de uso sistêmico (classe J1) com retenção de receita seguem a RDC 471/2021.
        String classe = item.therapeuticClass() == null ? "" : item.therapeuticClass();
        boolean antimicrobiano = vazio(item.controlList()) && tarja.retemReceita() && classe.matches("(?i)^J1[\\s\\S]*");
        String listaDeControle = item.controlList() != null ? item.controlList() : antimicrobiano ? "ANTIMICROBIANO" : null;

        List<String> avisos = new ArrayList<>();
        if (!vazio(item.registrationStatus()) && !"Ativo".equals(item.registrationStatus())) {
            avisos.add("O registro consta como " + item.registrationStatus().toLowerCase(Locale.ROOT)
                + " nos dados abertos da ANVISA; confirme antes de comprar.");
        }
        if (Boolean.TRUE.equals(item.hospitalOnly())) avisos.add("Embalagem hospitalar: não pode ser vendida no balcão pelo PMC.");
        if (Boolean.FALSE.equals(item.marketedLastYear())) avisos.add("Não foi comercializado pelo fabricante no último ano.");
        if (antimicrobiano) avisos.add("Marcado como antimicrobiano pela classe terapêutica (J1): a receita fica retida.");
        else if (tarja.retemReceita() && vazio(listaDeControle)) avisos.add("Retém receita: escolha a lista de controle (Portaria 344/98) na aba Regulatório.");
        if (Boolean.TRUE.equals(item.icmsExempt())) avisos.add("Pode ter isenção de ICMS; confira o preço com o contador.");

        String apresentacao = item.presentation();
        String concentracao = concentracao(apresentacao);
        String tipo = tipoDeMedicamento(item.productType());
        RascunhoResponse rascunho = new RascunhoResponse(
            Textos.aparar(TextosDaTabela.iniciaisMaiusculas(item.productName()) + " " + (apresentacao != null ? apresentacao : "")),
            !vazio(item.substance()) ? TextosDaTabela.iniciaisMaiusculas(item.substance()) : "",
            concentracao != null ? concentracao : "",
            apresentacao != null ? apresentacao : "",
            !vazio(item.laboratory()) ? TextosDaTabela.iniciaisMaiusculas(item.laboratory()) : "",
            ean != null ? ean : item.ean1() != null ? item.ean1() : "",
            item.pmc(),
            item.registration() != null ? item.registration() : "",
            tipo != null ? tipo : "",
            tarja.tarja() != null ? tarja.tarja() : "",
            listaDeControle != null ? listaDeControle : "",
            tarja.exigeReceita(),
            tarja.retemReceita());
        return new CatalogoResponse(item, avisos, rascunho);
    }

    /** Categoria da farmácia para a classe terapêutica; controlados (menos antimicrobianos) vão para "Controlados". */
    static String categoria(String classeTerapeutica, boolean controlado) {
        if (controlado) return "Controlados";
        String codigo = (classeTerapeutica == null ? "" : classeTerapeutica).split(" ", -1)[0].toUpperCase(Locale.ROOT);
        for (String[] regra : CATEGORIAS) {
            if (Pattern.compile(regra[0]).matcher(codigo).find()) return regra[1];
        }
        return "Outros medicamentos";
    }

    static boolean vazio(String texto) {
        return texto == null || texto.isEmpty();
    }

    static String nuloSeVazio(String texto) {
        return vazio(texto) ? null : texto;
    }
}
