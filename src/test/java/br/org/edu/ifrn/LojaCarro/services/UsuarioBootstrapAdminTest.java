package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.model.PapelUsuario;
import br.org.edu.ifrn.LojaCarro.model.Usuario;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;
import br.org.edu.ifrn.LojaCarro.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioBootstrapAdminTest {

    private static final String EMAIL = "adm@gmail.com";
    private static final String PASSWORD = "strong-test-password";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CarroRepository carroRepository;

    @Mock
    private LogService logService;

    @Mock
    private SessaoService sessaoService;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void criaAdministradorComSenhaCriptografadaQuandoContaNaoExiste() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        boolean criado = usuarioService.bootstrapAdminIfAbsent(EMAIL, PASSWORD);

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        Usuario salvo = usuarioCaptor.getValue();
        assertThat(criado).isTrue();
        assertThat(salvo.getNome()).isEqualTo("Administrador");
        assertThat(salvo.getEmail()).isEqualTo(EMAIL);
        assertThat(salvo.getPapel()).isEqualTo(PapelUsuario.ADMIN);
        assertThat(salvo.getSenha()).isNotEqualTo(PASSWORD);
        verify(logService).registrar("CRIAR", "Usuario", "Conta administradora inicial criada");
    }

    @Test
    void naoAlteraContaExistente() {
        Usuario existente = new Usuario("Administrador", EMAIL, "hash-existente");
        existente.setPapel(PapelUsuario.USER);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existente));

        boolean criado = usuarioService.bootstrapAdminIfAbsent(EMAIL, PASSWORD);

        assertThat(criado).isFalse();
        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(logService, never()).registrar(any(), any(), any());
    }
}
