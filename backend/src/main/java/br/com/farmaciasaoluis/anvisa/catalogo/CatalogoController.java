package br.com.farmaciasaoluis.anvisa.catalogo;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.anvisa.catalogo.dto.CadastroEmMassaRequest;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CadastroEmMassaResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.PrecoFabricaResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.SituacaoResponse;
import br.com.farmaciasaoluis.comum.operador.Operador;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;

/** Tabelas da ANVISA/CMED (/api/catalog): consulta e "cadastrar todos no estoque". */
@RestController
@RequestMapping("/api/catalog")
class CatalogoController {

    private final CatalogoService catalogo;
    private final Operador operador;

    CatalogoController(CatalogoService catalogo, Operador operador) {
        this.catalogo = catalogo;
        this.operador = operador;
    }

    @GetMapping("/status")
    SituacaoResponse situacao() {
        return catalogo.situacao();
    }

    @GetMapping("/search")
    List<CatalogoResponse> buscar(@RequestParam(name = "q", required = false) String consulta) {
        return catalogo.buscar(consulta);
    }

    /** Sem resultado, o corpo é o JSON null. */
    @GetMapping("/ean/{ean}")
    @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = CatalogoResponse.class)))
    ResponseEntity<Object> porEan(@PathVariable String ean) {
        CatalogoResponse item = catalogo.buscarPorEan(ean);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(item == null ? "null" : item);
    }

    @GetMapping("/factory-prices")
    Map<String, PrecoFabricaResponse> precosFabrica() {
        return catalogo.precosFabrica();
    }

    @PostMapping("/register-all")
    @ResponseStatus(HttpStatus.CREATED)
    CadastroEmMassaResponse cadastrarTodos(@Valid @RequestBody CadastroEmMassaRequest dados) {
        return catalogo.cadastrarTodos(dados, operador.usuarioId());
    }
}
