package br.com.farmaciasaoluis.anvisa.importacao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.anvisa.importacao.dto.ImportacaoFiltro;
import br.com.farmaciasaoluis.anvisa.importacao.dto.ImportacaoResponse;
import br.com.farmaciasaoluis.comum.operador.Operador;

/** Importação da lista da CMED e dos registros da ANVISA (/api/catalog/import). */
@RestController
class ImportacaoController {

    private final ImportacaoService importacao;
    private final Operador operador;

    ImportacaoController(ImportacaoService importacao, Operador operador) {
        this.importacao = importacao;
        this.operador = operador;
    }

    /** O arquivo vem no corpo da requisição (application/octet-stream); a lista da CMED tem ~15 MB e o CSV ~50 MB. */
    @PostMapping("/api/catalog/import")
    @ResponseStatus(HttpStatus.CREATED)
    ImportacaoResponse importar(@RequestBody(required = false) byte[] arquivo, ImportacaoFiltro filtro) {
        return importacao.importar(arquivo, filtro.fileName(), filtro.icmsRate(), operador.usuarioId());
    }
}
