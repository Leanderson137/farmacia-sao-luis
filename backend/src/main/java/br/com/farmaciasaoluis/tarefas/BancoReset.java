package br.com.farmaciasaoluis.tarefas;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.config.Migracoes;

/** Apaga TODAS as tabelas e recria o banco do zero (npm run tarefa -- bancoReset --yes). */
@Component
public class BancoReset {

    private final Migracoes migracoes;

    public BancoReset(Migracoes migracoes) {
        this.migracoes = migracoes;
    }

    public int run(boolean yes) {
        if (!yes) {
            System.err.println("Isto apaga TODOS os dados do banco. Rode novamente com --yes para confirmar:");
            System.err.println("  npm run tarefa -- bancoReset --yes");
            return 1;
        }
        migracoes.apagarTudo();
        System.out.println("Banco apagado.");
        int ran = migracoes.aplicar();
        System.out.println(ran > 0 ? ran + " migração(ões) aplicada(s)." : "Banco já está atualizado.");
        return 0;
    }
}
