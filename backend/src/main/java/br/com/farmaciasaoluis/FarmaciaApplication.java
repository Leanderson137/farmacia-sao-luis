package br.com.farmaciasaoluis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Sistema da Farmácia São Luís: um monólito modular dividido por área do negócio.
 * Cada pacote abaixo deste é um módulo (produtos, estoque, vendas, compras, financeiro...).
 *
 * Sem a propriedade "tarefa" o sistema sobe o servidor web (API + telas).
 * Com ela (npm run tarefa -- estoqueTeste, zerarDados...) roda só a tarefa pedida e sai.
 */
@SpringBootApplication
@EnableScheduling
public class FarmaciaApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(FarmaciaApplication.class);
        if (System.getProperty("tarefa") != null) {
            app.setWebApplicationType(WebApplicationType.NONE);
            app.setAdditionalProfiles("tarefa");
        }
        app.run(args);
    }
}
