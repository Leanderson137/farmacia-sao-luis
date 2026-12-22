package br.com.farmaciasaoluis.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga as rotinas automáticas (@Scheduled): backup diário, alertas de validade e contas dos gastos fixos.
 * Os testes desligam com ROTINAS=desligadas, para não fazer backup do banco de teste nem mexer em nada fora dele.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "ROTINAS", havingValue = "ligadas", matchIfMissing = true)
public class Rotinas {
}
