package br.com.farmaciasaoluis.vendas.campanhas;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.produtos.Produtos;
import br.com.farmaciasaoluis.vendas.campanhas.dto.CampanhaRequest;
import br.com.farmaciasaoluis.vendas.campanhas.dto.CampanhaResponse;

/**
 * Campanhas de desconto por produto ou categoria, aplicadas sozinhas no caixa durante o período.
 * melhorPara() é usado pelo caixa.
 */
@Service
public class CampanhaService {

    private final CampanhaRepository repository;
    private final Produtos produtos;

    CampanhaService(CampanhaRepository repository, Produtos produtos) {
        this.repository = repository;
        this.produtos = produtos;
    }

    /** A campanha que vale agora para um produto. */
    public record CampanhaAtiva(String id, String nome, Double descontoPercentual) {
    }

    @Transactional(readOnly = true)
    public Optional<CampanhaAtiva> melhorPara(String produtoId, String categoriaId) {
        return repository.melhorPara(produtoId, categoriaId);
    }

    @Transactional(readOnly = true)
    List<CampanhaResponse> ativas() {
        return repository.ativas();
    }

    @Transactional(readOnly = true)
    List<CampanhaResponse> listar() {
        return repository.listar();
    }

    @Transactional
    CampanhaResponse cadastrar(CampanhaRequest dados, UUID usuarioId) {
        CampanhaEntity campanha = new CampanhaEntity();
        aplicar(dados, campanha);
        campanha.setCriadaPor(usuarioId);
        return repository.buscar(repository.saveAndFlush(campanha).getId().toString()).orElseThrow();
    }

    @Transactional
    CampanhaResponse atualizar(String id, CampanhaRequest dados) {
        CampanhaEntity nova = new CampanhaEntity(); // confere os dados antes de procurar a campanha
        aplicar(dados, nova);
        CampanhaEntity campanha = repository.findById(id(id)).orElseThrow(() -> new ApiException("Campanha não encontrada.", 404));
        aplicar(dados, campanha);
        repository.saveAndFlush(campanha);
        return repository.buscar(id).orElseThrow();
    }

    @Transactional
    void excluir(String id) {
        CampanhaEntity campanha = repository.findById(id(id)).orElseThrow(() -> new ApiException("Campanha não encontrada.", 404));
        repository.delete(campanha);
    }

    /** Confere as regras e copia para a entity. */
    private void aplicar(CampanhaRequest d, CampanhaEntity c) {
        String nome = d.name() == null ? "" : d.name();
        double desconto = d.discountPercent() == null ? Double.NaN : d.discountPercent();
        Instant inicio = Datas.instante(d.startsAt());
        Instant fim = Datas.instante(d.endsAt());
        if (nome.isEmpty() || nome.length() > 120) throw new ApiException("Informe um nome de campanha com até 120 caracteres.");
        if (!Double.isFinite(desconto) || desconto <= 0 || desconto > 100) {
            throw new ApiException("O desconto da campanha deve ser maior que 0% e no máximo 100%.");
        }
        if ((d.productId() != null) == (d.categoryId() != null)) throw new ApiException("Escolha um produto ou uma categoria para a campanha.");
        if (inicio == null || fim == null || !inicio.isBefore(fim)) {
            throw new ApiException("Informe um período válido: o início deve ser antes do fim.");
        }
        UUID produto = id(d.productId());
        UUID categoria = id(d.categoryId());
        if (produto != null && !produtos.existe(produto)) throw new ApiException("Produto da campanha não encontrado.", 404);
        if (categoria != null && !produtos.categoriaExiste(categoria)) throw new ApiException("Categoria da campanha não encontrada.", 404);
        c.setNome(nome);
        c.setDescontoPercentual(BigDecimal.valueOf(desconto));
        c.setProdutoId(produto);
        c.setCategoriaId(categoria);
        c.setInicio(inicio.atOffset(ZoneOffset.UTC));
        c.setFim(fim.atOffset(ZoneOffset.UTC));
        c.setAtiva(!Boolean.FALSE.equals(d.active()));
    }

    private static UUID id(String texto) {
        if (texto == null) return null;
        if (!texto.matches(Formatos.UUID)) throw new ApiException("Os dados informados são inválidos.");
        return UUID.fromString(texto);
    }
}
