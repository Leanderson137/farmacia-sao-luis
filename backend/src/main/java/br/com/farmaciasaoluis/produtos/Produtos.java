package br.com.farmaciasaoluis.produtos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.produtos.cadastro.ProdutoEntity;
import br.com.farmaciasaoluis.produtos.cadastro.ProdutoRepository;
import br.com.farmaciasaoluis.produtos.categorias.CategoriaRepository;
import tools.jackson.databind.json.JsonMapper;

/** Porta de entrada da área de produtos para as outras áreas (vendas, campanhas e a tabela da ANVISA). */
@Service
public class Produtos {

    private final ProdutoRepository repository;
    private final CategoriaRepository categorias;
    private final JsonMapper json;

    Produtos(ProdutoRepository repository, CategoriaRepository categorias, JsonMapper json) {
        this.repository = repository;
        this.categorias = categorias;
        this.json = json;
    }

    /** O que o caixa precisa saber do produto. */
    public record ProdutoParaVenda(String id, String nome, String categoriaId, BigDecimal precoDeVenda, boolean exigeReceita,
                                   boolean retemReceita, String listaDeControle, boolean ativo) {
    }

    /** O produto travado até o fim da venda (o preço não muda no meio da venda). */
    @Transactional
    public Optional<ProdutoParaVenda> travarParaVenda(String id) {
        return repository.buscarParaAlterar(UUID.fromString(id)).map(Produtos::paraVenda);
    }

    @Transactional(readOnly = true)
    public boolean existe(UUID id) {
        return repository.existsById(id);
    }

    @Transactional(readOnly = true)
    public boolean categoriaExiste(UUID id) {
        return categorias.existsById(id);
    }

    /**
     * Um produto montado a partir da tabela da CMED. Nasce inativo: só aparece na venda depois da primeira
     * entrada no estoque (nota de compra), que ativa o produto.
     */
    public record ProdutoDoCatalogo(String nome, String principioAtivo, String concentracao, String apresentacao, String fabricante,
                                    String codigoInterno, String codigoDeBarras, String categoriaId, BigDecimal precoDeVenda, BigDecimal pmc, int estoqueMinimo,
                                    int diasDeAlerta, String registroAnvisa, String tipoDeMedicamento, String tarja, String listaDeControle,
                                    boolean exigeReceita, boolean retemReceita, String criadoPor, String ggrem,
                                    BigDecimal precoNaTabela) {
    }

    /** Cadastra de uma vez (em lotes de 2000) os produtos vindos da tabela. */
    @Transactional
    public void cadastrarDoCatalogo(List<ProdutoDoCatalogo> novos) {
        for (int inicio = 0; inicio < novos.size(); inicio += 2000) {
            List<Map<String, Object>> linhas = new ArrayList<>();
            for (ProdutoDoCatalogo p : novos.subList(inicio, Math.min(inicio + 2000, novos.size()))) {
                Map<String, Object> linha = new LinkedHashMap<>();
                linha.put("name", p.nome());
                linha.put("active_ingredient", p.principioAtivo());
                linha.put("concentration", p.concentracao());
                linha.put("presentation", p.apresentacao());
                linha.put("manufacturer", p.fabricante());
                linha.put("sku", p.codigoInterno());
                linha.put("barcode", p.codigoDeBarras());
                linha.put("category_id", p.categoriaId());
                linha.put("sale_price", p.precoDeVenda());
                linha.put("pmc", p.pmc());
                linha.put("minimum_stock", p.estoqueMinimo());
                linha.put("alert_days_before_expiry", p.diasDeAlerta());
                linha.put("anvisa_registration", p.registroAnvisa());
                linha.put("drug_type", p.tipoDeMedicamento());
                linha.put("tarja", p.tarja());
                linha.put("control_list", p.listaDeControle());
                linha.put("requires_prescription", p.exigeReceita());
                linha.put("retains_prescription", p.retemReceita());
                linha.put("active", false);
                linha.put("created_by", p.criadoPor());
                linha.put("catalog_ggrem", p.ggrem());
                linha.put("catalog_sale_price", p.precoNaTabela());
                linhas.add(linha);
            }
            repository.inserirEmLote(json.writeValueAsString(linhas));
        }
    }

    /** Produtos que já vieram da tabela: PMC e preço de venda acompanham a lista nova, se o preço não foi mexido. */
    @Transactional
    public int atualizarPrecosDaTabela() {
        return repository.atualizarPrecosDaTabela();
    }

    /** Códigos de barras e GGREM (código da CMED) já usados pelos produtos da farmácia. */
    public record CodigosUsados(Set<String> codigosDeBarras, Set<String> ggrems) {
    }

    @Transactional(readOnly = true)
    public CodigosUsados codigosUsados() {
        Set<String> codigos = new HashSet<>();
        Set<String> ggrems = new HashSet<>();
        for (Object[] linha : repository.codigosUsados()) {
            if (linha[0] != null && !linha[0].toString().isEmpty()) codigos.add(linha[0].toString());
            if (linha[1] != null && !linha[1].toString().isEmpty()) ggrems.add(linha[1].toString());
        }
        return new CodigosUsados(codigos, ggrems);
    }

    /** Id da categoria com esse nome (cria se não existir). */
    @Transactional
    public String garantirCategoria(String nome) {
        return categorias.garantir(nome);
    }

    private static ProdutoParaVenda paraVenda(ProdutoEntity p) {
        return new ProdutoParaVenda(p.getId().toString(), p.getNome(), p.getCategoriaId().toString(), p.getPrecoVenda(),
            Boolean.TRUE.equals(p.getExigeReceita()), Boolean.TRUE.equals(p.getRetemReceita()), p.getListaDeControle(),
            Boolean.TRUE.equals(p.getAtivo()));
    }
}
