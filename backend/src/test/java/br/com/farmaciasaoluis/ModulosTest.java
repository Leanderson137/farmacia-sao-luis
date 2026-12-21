package br.com.farmaciasaoluis;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Confere as fronteiras dos módulos: nenhum ciclo entre áreas e nenhum acesso a classes internas de outro módulo. */
class ModulosTest {

    @Test
    void modulosRespeitamAsFronteiras() {
        ApplicationModules.of(FarmaciaApplication.class).verify();
    }
}
