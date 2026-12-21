package br.com.farmaciasaoluis.tarefas;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Tarefas de manutenção, rodadas pelo Maven (npm run tarefa -- estoqueTeste, zerarDados, bancoReset ou migrar).
 * O sistema sobe sem o servidor web, faz a tarefa e termina.
 */
@Component
public class Tarefas implements ApplicationRunner {

    private final ConfigurableApplicationContext context;
    private final EstoqueDeTeste estoqueDeTeste;
    private final ZerarDados zerarDados;
    private final BancoReset bancoReset;

    public Tarefas(ConfigurableApplicationContext context, EstoqueDeTeste estoqueDeTeste, ZerarDados zerarDados, BancoReset bancoReset) {
        this.context = context;
        this.estoqueDeTeste = estoqueDeTeste;
        this.zerarDados = zerarDados;
        this.bancoReset = bancoReset;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        String tarefa = System.getProperty("tarefa");
        if (tarefa == null) return;
        List<String> args = Arrays.asList(arguments.getSourceArgs());
        int code = 0;
        try {
            switch (tarefa) {
                case "estoqueTeste" -> {
                    if (args.contains("--remover")) estoqueDeTeste.remover();
                    else estoqueDeTeste.lancar();
                }
                case "zerarDados" -> code = zerarDados.run(args.contains("--yes"), args.contains("--manter-cadastros"));
                case "bancoReset" -> code = bancoReset.run(args.contains("--yes"));
                case "migrar" -> System.out.println("Banco atualizado.");
                default -> {
                    System.err.println("Tarefa desconhecida: " + tarefa);
                    code = 1;
                }
            }
        } catch (RuntimeException error) {
            System.err.println("\nErro: " + error.getMessage());
            code = 1;
        }
        int exit = code;
        System.exit(SpringApplication.exit(context, () -> exit));
    }
}
