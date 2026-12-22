package br.com.farmaciasaoluis.config;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Documentação da API (Swagger), em http://127.0.0.1:5000/documentacao.
 *
 * As rotas são agrupadas pela pasta do controller (ex.: estoque/lotes vira "Estoque / Lotes") e cada operação
 * recebe como resumo o nome do método (ex.: registrarRecebimento vira "Registrar recebimento"). Assim a
 * documentação acompanha o código sozinha, sem anotação em cada controller.
 */
@Configuration
public class DocumentacaoDaApi {

    private static final String BASE = "br.com.farmaciasaoluis.";

    /** Nome de cada pasta como aparece na documentação. */
    private static final Map<String, String> NOMES = Map.ofEntries(
        Map.entry("anvisa", "ANVISA"), Map.entry("catalogo", "Catálogo"), Map.entry("importacao", "Importação"),
        Map.entry("auditoria", "Auditoria"), Map.entry("clientes", "Clientes"),
        Map.entry("compras", "Compras"), Map.entry("fornecedores", "Fornecedores"), Map.entry("notas", "Notas de entrada"),
        Map.entry("pedidos", "Pedidos"), Map.entry("configuracoes", "Configurações"), Map.entry("backup", "Backup"),
        Map.entry("empresa", "Empresa"), Map.entry("fiscal", "Notas fiscais"), Map.entry("controlados", "Controlados"),
        Map.entry("estoque", "Estoque"), Map.entry("inventario", "Inventário"), Map.entry("lotes", "Lotes"),
        Map.entry("movimentacoes", "Movimentações"), Map.entry("validade", "Validade"),
        Map.entry("financeiro", "Financeiro"), Map.entry("contas", "Contas"), Map.entry("contaspagar", "Contas a pagar"),
        Map.entry("contasreceber", "Contas a receber"), Map.entry("dre", "DRE"), Map.entry("fluxocaixa", "Fluxo de caixa"),
        Map.entry("gastosfixos", "Gastos fixos"), Map.entry("lancamentos", "Lançamentos"),
        Map.entry("planodecontas", "Plano de contas"), Map.entry("taxas", "Taxas"),
        Map.entry("produtos", "Produtos"), Map.entry("cadastro", "Cadastro"), Map.entry("categorias", "Categorias"),
        Map.entry("relatorios", "Relatórios"), Map.entry("vendas", "Vendas"), Map.entry("campanhas", "Campanhas"),
        Map.entry("devolucoes", "Devoluções"), Map.entry("venda", "PDV e histórico"));

    @Bean
    OpenAPI documentacao() {
        return new OpenAPI().servers(List.of(new Server().url("/"))).info(new Info()
            .title("API da Farmácia São Luís")
            .version("2.0")
            .description("""
                API usada pelas telas do sistema. Não tem login: só aceita conexões deste computador.
                Os nomes no JSON são em inglês. Erros voltam como {"message": "..."} com o código HTTP \
                (400 dado inválido, 404 não encontrado, 409 conflito)."""));
    }

    /** Agrupa pela pasta do controller e usa o nome do método como resumo. */
    @Bean
    OperationCustomizer gruposEResumos() {
        return (operacao, metodo) -> {
            String pacote = metodo.getBeanType().getPackageName();
            if (pacote.startsWith(BASE)) {
                operacao.setTags(List.of(Stream.of(pacote.substring(BASE.length()).split("\\."))
                    .map(pasta -> NOMES.getOrDefault(pasta, pasta)).collect(Collectors.joining(" / "))));
            }
            operacao.setOperationId(metodo.getBeanType().getSimpleName().replace("Controller", "") + "." + metodo.getMethod().getName());
            if (operacao.getSummary() == null) operacao.setSummary(frase(metodo.getMethod().getName()));
            return operacao;
        };
    }

    /** registrarRecebimento → "Registrar recebimento". */
    static String frase(String nomeDoMetodo) {
        String separado = nomeDoMetodo.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT);
        return Character.toUpperCase(separado.charAt(0)) + separado.substring(1);
    }
}
