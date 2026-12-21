package br.com.farmaciasaoluis.clientes;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.clientes.dto.ClienteBuscaResponse;
import br.com.farmaciasaoluis.clientes.dto.ClienteRequest;
import br.com.farmaciasaoluis.clientes.dto.ClienteResponse;
import br.com.farmaciasaoluis.comum.validacao.Cpf;
import jakarta.validation.Valid;

/** Clientes (/api/customers). */
@RestController
@RequestMapping("/api/customers")
class ClienteController {

    private final ClienteService clientes;

    ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping("/lookup/{cpf}")
    ClienteBuscaResponse buscar(@PathVariable @Cpf String cpf) {
        return clientes.buscarPorCpf(cpf);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClienteResponse cadastrar(@Valid @RequestBody ClienteRequest dados) {
        return clientes.cadastrar(dados);
    }
}
