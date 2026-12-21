package br.com.farmaciasaoluis.configuracoes.empresa;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.configuracoes.empresa.dto.EmpresaRequest;
import br.com.farmaciasaoluis.configuracoes.empresa.dto.EmpresaResponse;
import jakarta.validation.Valid;

/** Dados da farmácia (/api/settings/company). */
@RestController
@RequestMapping("/api/settings/company")
class EmpresaController {

    private final EmpresaService empresa;
    private final Operador operador;

    EmpresaController(EmpresaService empresa, Operador operador) {
        this.empresa = empresa;
        this.operador = operador;
    }

    @GetMapping
    EmpresaResponse buscar() {
        return empresa.buscar();
    }

    @PutMapping
    EmpresaResponse atualizar(@Valid @RequestBody EmpresaRequest dados) {
        return empresa.atualizar(dados, operador.usuarioId());
    }
}
