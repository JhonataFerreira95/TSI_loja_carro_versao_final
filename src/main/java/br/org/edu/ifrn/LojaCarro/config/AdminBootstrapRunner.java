package br.org.edu.ifrn.LojaCarro.config;

import br.org.edu.ifrn.LojaCarro.services.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.bootstrap-admin", name = "enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminBootstrapRunner.class);
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UsuarioService usuarioService;
    private final String email;
    private final String password;

    public AdminBootstrapRunner(
            UsuarioService usuarioService,
            @Value("${app.bootstrap-admin.email:adm@gmail.com}") String email,
            @Value("${app.bootstrap-admin.password:}") String password) {
        this.usuarioService = usuarioService;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD must contain at least 12 characters.");
        }

        if (usuarioService.bootstrapAdminIfAbsent(email, password)) {
            logger.info("Bootstrap administrator account created.");
        } else {
            logger.info("Bootstrap administrator already exists; leaving the account unchanged.");
        }
    }
}
