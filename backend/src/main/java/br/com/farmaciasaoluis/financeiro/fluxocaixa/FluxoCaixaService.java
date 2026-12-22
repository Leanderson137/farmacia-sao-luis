package br.com.farmaciasaoluis.financeiro.fluxocaixa;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.financeiro.fluxocaixa.dto.FluxoCaixaFiltro;
import br.com.farmaciasaoluis.financeiro.fluxocaixa.dto.FluxoCaixaResponse;
import br.com.farmaciasaoluis.financeiro.gastosfixos.GastoFixoService;

/**
 * Fluxo de caixa diário: realizado (lançamentos) e previsto (contas a pagar e a receber em aberto).
 * Transferências entre contas não entram. O previsto só soma no saldo de hoje em diante.
 */
@Service
class FluxoCaixaService {

    private final FluxoCaixaRepository repository;
    private final GastoFixoService gastosFixos;

    FluxoCaixaService(FluxoCaixaRepository repository, GastoFixoService gastosFixos) {
        this.repository = repository;
        this.gastosFixos = gastosFixos;
    }

    @Transactional
    FluxoCaixaResponse calcular(FluxoCaixaFiltro filtro) {
        gastosFixos.gerarContas();
        String hoje = Datas.hoje();
        String inicio = filtro.start() != null ? Datas.dia(filtro.start()) : hoje.substring(0, 8) + "01";
        String fim = filtro.end() != null ? Datas.dia(filtro.end()) : Datas.somaDias(hoje, 30);
        if (inicio.compareTo(fim) > 0) throw new ApiException("A data inicial deve ser anterior à final.");
        BigDecimal saldoInicial = repository.saldoAntesDe(inicio);
        long saldo = Dinheiro.centavos(saldoInicial);
        List<FluxoCaixaResponse.Dia> dias = new ArrayList<>();
        for (FluxoCaixaRepository.Dia dia : repository.dias(inicio, fim)) {
            saldo += Dinheiro.centavos(dia.realizedIn()) - Dinheiro.centavos(dia.realizedOut());
            if (dia.day().compareTo(hoje) >= 0) saldo += Dinheiro.centavos(dia.expectedIn()) - Dinheiro.centavos(dia.expectedOut());
            dias.add(new FluxoCaixaResponse.Dia(dia.day(), dia.realizedIn(), dia.realizedOut(), dia.expectedIn(), dia.expectedOut(), Dinheiro.reais(saldo)));
        }
        return new FluxoCaixaResponse(inicio, fim, saldoInicial, repository.atrasadas(inicio), dias);
    }
}
