package br.com.farmaciasaoluis.produtos.cadastro;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.estoque.EntradaNoEstoque;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoDetalheResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoFiltro;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoPorCodigoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoRequest;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosResumoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosSituacoesResponse;

/** Cadastro de produtos e a lista do estoque. */
@Service
class ProdutoService {

    /** Uma alteração registrada na auditoria: valor antigo e novo. */
    private record Mudanca(Object from, Object to) {
    }

    /** Os filtros já interpretados, como o ProdutoRepository recebe. */
    private record Busca(String busca, String palavras, String categoria, String ativo, String situacao) {
    }

    private final ProdutoRepository repository;
    private final AuditoriaService auditoria;

    ProdutoService(ProdutoRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    // ------------------------------------------------------------------ consultas

    /**
     * Lista de produtos. Com milhares de itens cadastrados (tabela da ANVISA), as telas pedem páginas:
     * limit até 500 (ou "all" para exportar).
     */
    @Transactional(readOnly = true)
    List<ProdutoResponse> listar(ProdutoFiltro filtro) {
        Busca b = busca(filtro);
        String inicio = null;
        if (b.busca() != null) {
            String primeira = semAcentos(filtro.search()).split("(?U)\\s+")[0];
            if (!primeira.isEmpty()) inicio = primeira + "%";
        }
        long limite = Integer.MAX_VALUE;
        long pular = 0;
        if (!"all".equals(filtro.limit())) {
            double pedido = filtro.limit() == null ? Double.NaN : Numeros.de(filtro.limit());
            limite = (long) Math.min(Math.max(pedido == 0 || Double.isNaN(pedido) ? 500 : pedido, 1), 500);
            double deslocamento = filtro.offset() == null ? Double.NaN : Numeros.de(filtro.offset());
            pular = (long) Math.max(deslocamento == 0 || Double.isNaN(deslocamento) ? 0 : deslocamento, 0);
        }
        return repository.listar(b.busca(), b.palavras(), b.categoria(), b.ativo(), b.situacao(),
            inicio, Objects.requireNonNullElse(filtro.sort(), ""), limite, pular);
    }

    /** Totais da lista filtrada: quantos produtos, unidades válidas e valor a custo. */
    @Transactional(readOnly = true)
    ProdutosResumoResponse resumir(ProdutoFiltro filtro) {
        Busca b = busca(filtro);
        return repository.resumir(b.busca(), b.palavras(), b.categoria(), b.ativo(), b.situacao());
    }

    /** Contagem de cada situação para os filtros da tela de estoque (respeita só a busca e a categoria). */
    @Transactional(readOnly = true)
    ProdutosSituacoesResponse contarSituacoes(ProdutoFiltro filtro) {
        Busca b = busca(new ProdutoFiltro(filtro.search(), filtro.categoryId(), "all", null, null, null, null, null, null));
        return repository.contarSituacoes(b.busca(), b.palavras(), b.categoria(), b.ativo(), b.situacao());
    }

    @Transactional(readOnly = true)
    ProdutoDetalheResponse buscar(String id) {
        ProdutoResponse produto = repository.buscar(id).orElseThrow(() -> new ApiException("Produto não encontrado.", 404));
        return new ProdutoDetalheResponse(produto, repository.lotes(id));
    }

    @Transactional(readOnly = true)
    ProdutoPorCodigoResponse buscarPorCodigo(String codigo) {
        return new ProdutoPorCodigoResponse(repository.buscarPorCodigo(codigo.strip()).orElse(null));
    }

    /**
     * Interpreta os filtros da tela. A busca aceita até 6 palavras, sem diferenciar acentos.
     * situation tem prioridade; lowStock e controlled são a forma antiga de pedir "low" e "controlled".
     */
    private static Busca busca(ProdutoFiltro filtro) {
        String busca = filtro.search();
        String palavras = null;
        if (busca != null) {
            if (busca.length() > 100) busca = busca.substring(0, 100);
            palavras = String.join(" ", Arrays.stream(semAcentos(busca).split("(?U)\\s+")).filter(p -> !p.isEmpty()).limit(6).toList());
        }
        String situacao = filtro.situation() != null ? filtro.situation()
            : "true".equals(filtro.lowStock()) ? "low" : "true".equals(filtro.controlled()) ? "controlled" : null;
        String ativo = "inactive".equals(situacao) ? "false" : filtro.active();
        ativo = "all".equals(ativo) ? null : "false".equals(ativo) ? "false" : "true";
        return new Busca(busca, palavras, filtro.categoryId(), ativo, situacao);
    }

    private static String semAcentos(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("[\\u0300-\\u036f]", "").toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ cadastro

    /** Cadastra o produto. Sem código interno (SKU), gera um como FSL-1A2B3C4D. */
    @Transactional
    ProdutoDetalheResponse cadastrar(ProdutoRequest dados, UUID usuarioId) {
        ProdutoEntity produto = new ProdutoEntity();
        aplicar(dados, produto);
        if (produto.getCodigoInterno() == null) {
            produto.setCodigoInterno("FSL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        }
        produto.setCriadoPor(usuarioId);
        String id = repository.saveAndFlush(produto).getId().toString();
        Map<String, Object> registrado = valores(dados);
        registrado.put("sku", produto.getCodigoInterno());
        auditoria.registrar(usuarioId, "create", "product", id, null, registrado);
        return buscar(id);
    }

    /**
     * Altera o produto e registra na auditoria só o que mudou (de → para). Mudança de preço fica como "price_change".
     * Código interno vazio mantém o atual.
     */
    @Transactional
    ProdutoDetalheResponse atualizar(String id, ProdutoRequest dados, UUID usuarioId) {
        ProdutoEntity produto = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new ApiException("Produto não encontrado.", 404));
        Map<String, Object> antes = valores(produto);
        Map<String, Object> depois = valores(dados);
        if (dados.sku() == null) {
            antes.remove("sku");
            depois.remove("sku");
        }
        String skuAtual = produto.getCodigoInterno();
        aplicar(dados, produto);
        if (dados.sku() == null) produto.setCodigoInterno(skuAtual);
        repository.saveAndFlush(produto);

        Map<String, Mudanca> mudou = new LinkedHashMap<>();
        depois.forEach((campo, novo) -> {
            Object antigo = antes.get(campo);
            if (!igual(antigo, novo)) mudou.put(campo, new Mudanca(antigo, novo));
        });
        if (!mudou.isEmpty()) {
            auditoria.registrar(usuarioId, mudou.containsKey("salePrice") ? "price_change" : "update", "product", id, null, mudou);
        }
        return buscar(id);
    }

    /** Mercadoria entrou no estoque: o produto fica ativo (os da tabela da ANVISA começam inativos) e guarda o último custo. */
    @EventListener
    void aoEntrarNoEstoque(EntradaNoEstoque entrada) {
        repository.ativarComCusto(entrada.produtoId(), entrada.custoUnitario());
    }

    /** Copia o formulário para a entity. */
    private static void aplicar(ProdutoRequest d, ProdutoEntity p) {
        p.setNome(d.name());
        p.setPrincipioAtivo(d.activeIngredient());
        p.setConcentracao(d.concentration());
        p.setApresentacao(d.presentation());
        p.setFabricante(d.manufacturer());
        p.setRegistroAnvisa(d.anvisaRegistration());
        p.setCodigoDeBarras(d.barcode());
        p.setCodigoInterno(d.sku());
        p.setCategoriaId(UUID.fromString(d.categoryId()));
        p.setUnidade(d.unitOfMeasure());
        p.setPrecoVenda(decimal(d.salePrice()));
        p.setPmc(decimal(d.pmc()));
        p.setEstoqueMinimo(d.minimumStock());
        p.setDiasDeAlertaDeValidade(d.alertDaysBeforeExpiry());
        p.setTipoDeMedicamento(d.drugType());
        p.setTarja(d.tarja());
        p.setListaDeControle(d.controlList());
        p.setExigeReceita(d.requiresPrescription());
        p.setRetemReceita(d.retainsPrescription());
        p.setNcm(d.ncm());
        p.setCest(d.cest());
        p.setOrigemFiscal(d.taxOrigin() == null ? null : d.taxOrigin().shortValue());
        p.setAtivo(d.active());
    }

    /** Os campos do formulário, com os nomes que a tela usa (é assim que ficam na auditoria). */
    private static Map<String, Object> valores(ProdutoRequest d) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("name", d.name());
        v.put("activeIngredient", d.activeIngredient());
        v.put("concentration", d.concentration());
        v.put("presentation", d.presentation());
        v.put("manufacturer", d.manufacturer());
        v.put("anvisaRegistration", d.anvisaRegistration());
        v.put("barcode", d.barcode());
        v.put("sku", d.sku());
        v.put("categoryId", d.categoryId());
        v.put("unitOfMeasure", d.unitOfMeasure());
        v.put("salePrice", d.salePrice());
        v.put("pmc", d.pmc());
        v.put("minimumStock", d.minimumStock());
        v.put("alertDaysBeforeExpiry", d.alertDaysBeforeExpiry());
        v.put("drugType", d.drugType());
        v.put("tarja", d.tarja());
        v.put("controlList", d.controlList());
        v.put("requiresPrescription", d.requiresPrescription());
        v.put("retainsPrescription", d.retainsPrescription());
        v.put("ncm", d.ncm());
        v.put("cest", d.cest());
        v.put("taxOrigin", d.taxOrigin());
        v.put("active", d.active());
        return v;
    }

    /** Os mesmos campos, como estão gravados (decimais e ids em texto, como o banco mostra). */
    private static Map<String, Object> valores(ProdutoEntity p) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("name", p.getNome());
        v.put("activeIngredient", p.getPrincipioAtivo());
        v.put("concentration", p.getConcentracao());
        v.put("presentation", p.getApresentacao());
        v.put("manufacturer", p.getFabricante());
        v.put("anvisaRegistration", p.getRegistroAnvisa());
        v.put("barcode", p.getCodigoDeBarras());
        v.put("sku", p.getCodigoInterno());
        v.put("categoryId", p.getCategoriaId() == null ? null : p.getCategoriaId().toString());
        v.put("unitOfMeasure", p.getUnidade());
        v.put("salePrice", texto(p.getPrecoVenda()));
        v.put("pmc", texto(p.getPmc()));
        v.put("minimumStock", p.getEstoqueMinimo());
        v.put("alertDaysBeforeExpiry", p.getDiasDeAlertaDeValidade());
        v.put("drugType", p.getTipoDeMedicamento());
        v.put("tarja", p.getTarja());
        v.put("controlList", p.getListaDeControle());
        v.put("requiresPrescription", p.getExigeReceita());
        v.put("retainsPrescription", p.getRetemReceita());
        v.put("ncm", p.getNcm());
        v.put("cest", p.getCest());
        v.put("taxOrigin", p.getOrigemFiscal() == null ? null : p.getOrigemFiscal().intValue());
        v.put("active", p.getAtivo());
        return v;
    }

    /** Números comparam pelo valor (12.50 = 12.5); o resto, pelo texto (vazio = null). */
    private static boolean igual(Object antigo, Object novo) {
        if (novo instanceof Number n && antigo != null) return Numeros.de(antigo) == n.doubleValue();
        return String.valueOf(antigo == null ? "" : antigo).equals(String.valueOf(novo == null ? "" : novo));
    }

    private static BigDecimal decimal(Double valor) {
        return valor == null ? null : BigDecimal.valueOf(valor);
    }

    private static String texto(BigDecimal valor) {
        return valor == null ? null : valor.toPlainString();
    }
}
