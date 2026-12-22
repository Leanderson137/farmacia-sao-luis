package br.com.farmaciasaoluis.vendas.venda;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.vendas.venda.dto.ComprovanteResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaFiltro;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRegistradaResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRequest;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaResumoResponse;
import jakarta.validation.Valid;

/** Vendas (/api/sales): registrar no caixa, histórico e comprovante. */
@RestController
@RequestMapping("/api/sales")
class VendaController {

    private final VendaService vendas;
    private final Operador operador;

    VendaController(VendaService vendas, Operador operador) {
        this.vendas = vendas;
        this.operador = operador;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    VendaRegistradaResponse registrar(@Valid @RequestBody VendaRequest dados) {
        return vendas.registrar(dados, operador.usuarioId());
    }

    @GetMapping
    List<VendaResumoResponse> listar(@Valid VendaFiltro filtro) {
        return vendas.listar(filtro);
    }

    @GetMapping("/{saleNumber}/receipt")
    ComprovanteResponse comprovante(@PathVariable String saleNumber) {
        return vendas.comprovante(saleNumber);
    }
}
