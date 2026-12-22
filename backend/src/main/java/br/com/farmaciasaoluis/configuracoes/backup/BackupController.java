package br.com.farmaciasaoluis.configuracoes.backup;

import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupArquivoResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigRequest;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupsResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.RestauracaoRequest;
import jakarta.validation.Valid;

/** Backup do banco (/api/backups): configuração, fazer agora, baixar, apagar, enviar e restaurar. */
@RestController
@RequestMapping("/api/backups")
class BackupController {

    private final BackupService backup;
    private final RestauracaoService restauracao;
    private final Operador operador;

    BackupController(BackupService backup, RestauracaoService restauracao, Operador operador) {
        this.backup = backup;
        this.restauracao = restauracao;
        this.operador = operador;
    }

    @GetMapping
    BackupsResponse listar() {
        return backup.listar();
    }

    @PutMapping("/settings")
    BackupConfigResponse configurar(@Valid @RequestBody BackupConfigRequest dados) {
        return backup.configurar(dados, operador.usuarioId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BackupArquivoResponse fazerAgora() {
        return backup.fazerAgora(operador.usuarioId());
    }

    /** Um backup trazido de outro lugar, no corpo da requisição (application/octet-stream). */
    @PostMapping("/upload")
    @ResponseStatus(HttpStatus.CREATED)
    BackupArquivoResponse enviar(@RequestBody(required = false) byte[] arquivo) {
        return backup.receber(arquivo, operador.usuarioId());
    }

    @GetMapping("/{nome}/file")
    ResponseEntity<FileSystemResource> baixar(@PathVariable String nome) {
        Path arquivo = backup.arquivo(nome);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(new FileSystemResource(arquivo));
    }

    @PostMapping("/{nome}/restore")
    MensagemResponse restaurar(@PathVariable String nome, @Valid @RequestBody RestauracaoRequest dados) {
        return restauracao.restaurar(nome, dados);
    }

    @DeleteMapping("/{nome}")
    MensagemResponse apagar(@PathVariable String nome) {
        return backup.apagar(nome, operador.usuarioId());
    }
}
