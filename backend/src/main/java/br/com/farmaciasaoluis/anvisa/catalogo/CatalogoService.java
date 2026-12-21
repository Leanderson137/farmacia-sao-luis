package br.com.farmaciasaoluis.anvisa.catalogo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.anvisa.TextosDaTabela;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CadastroEmMassaRequest;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CadastroEmMassaResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoItemResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.PrecoFabricaResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.RascunhoResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.SituacaoResponse;
import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.produtos.Produtos;

/**
 * Consulta às tabelas importadas (situação, busca, código de barras, Preço Fábrica) e o "cadastrar todos":
 * cada apresentação da lista da CMED que ainda não existe vira um produto (estoque zero, inativo).
 * Preço de venda: o PMC quando a lista o tem; senão o Preço Fábrica. Rodar de novo depois de importar
 * uma lista nova cadastra as apresentações novas e atualiza o PMC e o preço dos produtos cujo preço
 * não foi alterado à mão. Tudo pode ser editado depois.
 */
@Service
class CatalogoService {

    private static final int LIMITE = 60;

    private final CatalogoRepository repository;
    private final Produtos produtos;
    private final AuditoriaService auditoria;

    CatalogoService(CatalogoRepository repository, Produtos produtos, AuditoriaService auditoria) {
        this.repository = repository;
        this.produtos = produtos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    SituacaoResponse situacao() {
        Map<String, SituacaoResponse.Importacao> porTipo = new HashMap<>();
        for (SituacaoResponse.Importacao importacao : repository.importacoes()) porTipo.put(importacao.kind(), importacao);
        SituacaoResponse.Importacao cmed = porTipo.get("cmed_prices");
        if (cmed != null) cmed = cmed.comPmc(repository.quantidadeComPmc());
        return new SituacaoResponse(cmed, porTipo.get("anvisa_registrations"));
    }

    /** Busca por código (8 a 14 números) ou por até 6 palavras do nome, substância, apresentação ou laboratório. */
    @Transactional(readOnly = true)
    List<CatalogoResponse> buscar(String consulta) {
        String termo = Textos.aparar(consulta == null ? "" : consulta);
        if (termo.length() > 80) termo = termo.substring(0, 80);
        if (termo.length() < 2) return List.of();
        String numeros = termo.replaceAll("\\D", "");
        if (termo.matches("^\\d{8,14}$")) {
            return repository.buscarPorCodigo(numeros, LIMITE).stream()
                .map(item -> RascunhoProduto.comRascunho(item, Arrays.asList(item.ean1(), item.ean2(), item.ean3()).contains(numeros) ? numeros : null))
                .toList();
        }
        String palavras = String.join(" ", Arrays.stream(TextosDaTabela.semAcentos(termo).toLowerCase(Locale.ROOT).split("(?U)\\s+"))
            .filter(p -> !p.isEmpty()).limit(6).toList());
        return repository.buscarPorPalavras(palavras, LIMITE).stream().map(item -> RascunhoProduto.comRascunho(item, null)).toList();
    }

    /** Pelo código de barras; null quando a tabela não tem. */
    @Transactional(readOnly = true)
    CatalogoResponse buscarPorEan(String ean) {
        String numeros = ean.replaceAll("\\D", "");
        if (!numeros.matches("^\\d{8,14}$")) throw new ApiException("Código de barras inválido.");
        return repository.buscarPorEan(numeros).map(item -> RascunhoProduto.comRascunho(item, numeros)).orElse(null);
    }

    /** Preço Fábrica (CMED) de cada produto da farmácia, pelo código de barras. Usado para avisar compra acima do PF. */
    @Transactional(readOnly = true)
    Map<String, PrecoFabricaResponse> precosFabrica() {
        Map<String, PrecoFabricaResponse> precos = new LinkedHashMap<>();
        for (Object[] linha : repository.precosFabrica()) {
            precos.put((String) linha[0], new PrecoFabricaResponse(((Number) linha[1]).doubleValue(), ((Number) linha[2]).doubleValue()));
        }
        return precos;
    }

    @Transactional
    CadastroEmMassaResponse cadastrarTodos(CadastroEmMassaRequest dados, UUID usuarioId) {
        double estoqueMinimo = Objects.requireNonNullElse(dados.minimumStock(), 20.0);
        double diasDeAlerta = Objects.requireNonNullElse(dados.alertDaysBeforeExpiry(), 15.0);
        if (!inteiro(estoqueMinimo) || estoqueMinimo < 0) throw new ApiException("Estoque mínimo inválido.");
        if (!inteiro(diasDeAlerta) || diasDeAlerta < 1) throw new ApiException("Dias de alerta de validade inválidos.");
        List<CatalogoItemResponse> lista = repository.listaCompleta();
        if (lista.isEmpty()) throw new ApiException("Importe a lista de preços da CMED antes de cadastrar os produtos.");

        Produtos.CodigosUsados usados = produtos.codigosUsados();
        Set<String> codigosDeBarras = usados.codigosDeBarras();
        Map<String, String> categorias = new HashMap<>();
        List<Produtos.ProdutoDoCatalogo> novos = new ArrayList<>();
        int codigoRepetido = 0;
        int semPreco = 0;
        for (CatalogoItemResponse item : lista) {
            if (usados.ggrems().contains(item.ggrem())) continue;
            RascunhoResponse rascunho = RascunhoProduto.comRascunho(item, null).draft();
            Double preco = item.pmc() != null ? item.pmc() : item.pf();
            boolean controlado = !RascunhoProduto.vazio(rascunho.controlList()) || "preta".equals(rascunho.tarja());
            String categoria = categorias.computeIfAbsent(
                RascunhoProduto.categoria(item.therapeuticClass(), controlado && !"ANTIMICROBIANO".equals(rascunho.controlList())),
                produtos::garantirCategoria);
            String nome = rascunho.name().length() > 200 ? rascunho.name().substring(0, 200) : rascunho.name();
            String codigo = RascunhoProduto.nuloSeVazio(rascunho.barcode());
            if (codigo != null && codigosDeBarras.contains(codigo)) {
                codigoRepetido++;
                continue;
            }
            if (codigo != null) codigosDeBarras.add(codigo);
            if (preco == null) semPreco++;
            novos.add(new Produtos.ProdutoDoCatalogo(nome, RascunhoProduto.nuloSeVazio(rascunho.activeIngredient()),
                RascunhoProduto.nuloSeVazio(rascunho.concentration()), RascunhoProduto.nuloSeVazio(rascunho.presentation()),
                RascunhoProduto.nuloSeVazio(rascunho.manufacturer()), "CMED-" + item.ggrem(), codigo, categoria,
                preco != null ? preco : 0.0, item.pmc(), (int) estoqueMinimo, (int) diasDeAlerta,
                RascunhoProduto.nuloSeVazio(rascunho.anvisaRegistration()), RascunhoProduto.nuloSeVazio(rascunho.drugType()),
                RascunhoProduto.nuloSeVazio(rascunho.tarja()), RascunhoProduto.nuloSeVazio(rascunho.controlList()),
                rascunho.requiresPrescription(), rascunho.retainsPrescription(), usuarioId.toString(), item.ggrem(), preco));
        }
        produtos.cadastrarDoCatalogo(novos);
        int atualizados = produtos.atualizarPrecosDaTabela();
        CadastroEmMassaResponse resumo = new CadastroEmMassaResponse(novos.size(), 0L, atualizados, codigoRepetido, semPreco,
            estoqueMinimo, diasDeAlerta);
        auditoria.registrar(usuarioId, "bulk_create", "product", null, null, resumo);
        return resumo;
    }

    private static boolean inteiro(double valor) {
        return Double.isFinite(valor) && valor == Math.floor(valor);
    }
}
