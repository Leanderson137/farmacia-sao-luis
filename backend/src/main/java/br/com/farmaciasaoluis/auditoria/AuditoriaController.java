package br.com.farmaciasaoluis.auditoria;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.auditoria.dto.AuditoriaFiltro;
import br.com.farmaciasaoluis.auditoria.dto.AuditoriaResponse;
import jakarta.validation.Valid;

/** Trilha de auditoria (/api/audit). */
@RestController
@RequestMapping("/api/audit")
class AuditoriaController {

    private final AuditoriaService auditoria;

    AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @GetMapping
    List<AuditoriaResponse> listar(@Valid AuditoriaFiltro filtro) {
        return auditoria.listar(filtro);
    }
}
