package br.org.edu.ifrn.LojaCarro.config;

import br.org.edu.ifrn.LojaCarro.services.UsuarioService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AdminBootstrapRunnerTest {

    @Test
    void recusaSenhaAusenteOuCurtaAntesDeCriarAdministrador() {
        UsuarioService usuarioService = mock(UsuarioService.class);
        AdminBootstrapRunner runner = new AdminBootstrapRunner(usuarioService, "adm@gmail.com", "123456");

        assertThatThrownBy(() -> runner.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 12 characters");
        verifyNoInteractions(usuarioService);
    }
}
