package br.com.farmaciasaoluis.clientes;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.clientes.dto.ClienteBuscaResponse;
import br.com.farmaciasaoluis.clientes.dto.ClienteRequest;
import br.com.farmaciasaoluis.clientes.dto.ClienteResponse;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.util.Textos;

/** Clientes identificados pelo CPF no caixa. */
@Service
public class ClienteService {

    private final ClienteRepository repository;

    ClienteService(ClienteRepository repository) {
        this.repository = repository;
    }

    /** Procura pelo CPF (com ou sem pontuação). customer é null quando não tem cadastro. */
    @Transactional(readOnly = true)
    ClienteBuscaResponse buscarPorCpf(String cpf) {
        return new ClienteBuscaResponse(repository.findByCpf(Textos.somenteNumeros(cpf)).map(ClienteResponse::de).orElse(null));
    }

    /** Cliente identificado na venda: id, nome e CPF (o cadastro fica travado para leitura até o fim da venda). */
    public record ClienteDaVenda(String id, String nome, String cpf) {
    }

    @Transactional
    public Optional<ClienteDaVenda> buscarParaVenda(String id) {
        return repository.buscarParaLer(UUID.fromString(id)).map(c -> new ClienteDaVenda(c.getId().toString(), c.getNome(), c.getCpf()));
    }

    @Transactional
    ClienteResponse cadastrar(ClienteRequest dados) {
        if (repository.existsByCpf(dados.cpf())) {
            throw new ConflitoException("Já existe um cadastro com esse CPF. Pesquise o CPF para localizar o cliente.");
        }
        ClienteEntity cliente = new ClienteEntity();
        cliente.setNome(dados.name());
        cliente.setCpf(dados.cpf());
        cliente.setTelefone(dados.phone());
        return ClienteResponse.de(repository.saveAndFlush(cliente));
    }
}
