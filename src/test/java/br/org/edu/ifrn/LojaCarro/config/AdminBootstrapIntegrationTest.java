package br.org.edu.ifrn.LojaCarro.config;

import br.org.edu.ifrn.LojaCarro.model.PapelUsuario;
import br.org.edu.ifrn.LojaCarro.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.bootstrap-admin.enabled=true",
        "app.bootstrap-admin.email=bootstrap.admin@test.local",
        "app.bootstrap-admin.password=long-test-password-123"
})
class AdminBootstrapIntegrationTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void criaAdministradorNoBancoDuranteInicializacao() {
        var admin = usuarioRepository.findByEmail("bootstrap.admin@test.local").orElseThrow();

        assertThat(admin.getPapel()).isEqualTo(PapelUsuario.ADMIN);
        assertThat(admin.getSenha()).isNotEqualTo("long-test-password-123");
    }
}
