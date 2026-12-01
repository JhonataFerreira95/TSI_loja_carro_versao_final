package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.AgendamentoConflitoException;
import br.org.edu.ifrn.LojaCarro.model.Agendamento;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.StatusAgendamento;
import br.org.edu.ifrn.LojaCarro.model.StatusCarro;
import br.org.edu.ifrn.LojaCarro.model.Usuario;
import br.org.edu.ifrn.LojaCarro.repository.AgendamentoRepository;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {
    @Mock
    private AgendamentoRepository agendamentoRepository;

    @Mock
    private CarroRepository carroRepository;

    @Mock
    private SessaoService sessaoService;

    private AgendamentoService service;
    private Usuario cliente;
    private Carro carro;

    @BeforeEach
    void setUp() {
        service = new AgendamentoService(agendamentoRepository, carroRepository, sessaoService);
        cliente = new Usuario("Ana", "ana@example.com", "senha");
        cliente.setId(11L);
        carro = new Carro("Toyota Corolla", 2025);
        carro.setId(23L);
    }

    @Test
    void criaAgendamentoConfirmadoParaVeiculoDisponivel() {
        LocalDateTime inicio = LocalDate.now().plusDays(2).atTime(14, 0);
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        when(carroRepository.findByIdForUpdate(carro.getId())).thenReturn(Optional.of(carro));
        when(agendamentoRepository.existsByCliente_IdAndCarro_IdAndStatusIn(
                cliente.getId(), carro.getId(), List.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.PENDENTE)))
                .thenReturn(false);
        when(agendamentoRepository
                .findByCarro_IdAndDataHoraLessThanAndDataHoraGreaterThanAndStatusIn(
                        any(), any(), any(), anyCollection()))
                .thenReturn(List.of());
        when(agendamentoRepository.save(any(Agendamento.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Agendamento resultado = service.criar(carro.getId(), inicio, "Teste");

        assertSame(carro, resultado.getCarro());
        assertSame(cliente, resultado.getCliente());
        assertEquals(inicio, resultado.getDataHora());
        assertEquals("Teste", resultado.getObservacao());
        assertEquals(StatusAgendamento.CONFIRMADO, resultado.getStatus());
        verify(agendamentoRepository).save(resultado);
    }

    @Test
    void rejeitaSegundoAgendamentoAtivoDoMesmoClienteParaOMesmoVeiculo() {
        LocalDateTime inicio = LocalDate.now().plusDays(2).atTime(14, 30);
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        when(carroRepository.findByIdForUpdate(carro.getId())).thenReturn(Optional.of(carro));
        when(agendamentoRepository.existsByCliente_IdAndCarro_IdAndStatusIn(
                cliente.getId(), carro.getId(), List.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.PENDENTE)))
                .thenReturn(true);

        AgendamentoConflitoException exception = assertThrows(AgendamentoConflitoException.class,
                () -> service.criar(carro.getId(), inicio, "Segundo test drive"));

        assertEquals(
                "Você já possui um agendamento ativo para este veículo. Cancele-o antes de agendar novamente.",
                exception.getMessage());
        verify(agendamentoRepository, never()).save(any(Agendamento.class));
        verify(agendamentoRepository, never())
                .findByCarro_IdAndDataHoraLessThanAndDataHoraGreaterThanAndStatusIn(
                        any(), any(), any(), anyCollection());
    }

    @Test
    void exigeUsuarioAutenticadoParaCriarAgendamento() {
        when(sessaoService.usuarioLogado()).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.criar(carro.getId(), LocalDate.now().plusDays(2).atTime(14, 0), null));

        verify(carroRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void rejeitaHorarioForaDoExpedienteAntesDeConsultarVeiculo() {
        LocalDateTime foraDoExpediente = LocalDate.now().plusDays(2).atTime(8, 30);
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));

        assertThrows(IllegalArgumentException.class,
                () -> service.criar(carro.getId(), foraDoExpediente, null));

        verify(carroRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void rejeitaVeiculoIndisponivel() {
        carro.setStatus(StatusCarro.VENDIDO);
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        when(carroRepository.findByIdForUpdate(carro.getId())).thenReturn(Optional.of(carro));

        assertThrows(IllegalArgumentException.class,
                () -> service.criar(carro.getId(), LocalDate.now().plusDays(2).atTime(14, 0), null));

        verify(agendamentoRepository, never())
                .findByCarro_IdAndDataHoraLessThanAndDataHoraGreaterThanAndStatusIn(
                        any(), any(), any(), anyCollection());
        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void rejeitaHorarioOcupado() {
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        when(carroRepository.findByIdForUpdate(carro.getId())).thenReturn(Optional.of(carro));
        when(agendamentoRepository
                .findByCarro_IdAndDataHoraLessThanAndDataHoraGreaterThanAndStatusIn(
                        any(), any(), any(), anyCollection()))
                .thenReturn(List.of(new Agendamento()));

        assertThrows(AgendamentoConflitoException.class,
                () -> service.criar(carro.getId(), LocalDate.now().plusDays(2).atTime(14, 0), null));

        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void cancelaAgendamentoFuturoDoClienteLogado() {
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        Agendamento agendamento = agendamentoDoCliente(
                cliente, LocalDateTime.now().plusDays(2), StatusAgendamento.CONFIRMADO);
        when(agendamentoRepository.findById(agendamento.getId())).thenReturn(Optional.of(agendamento));
        when(agendamentoRepository.save(agendamento)).thenReturn(agendamento);

        Agendamento resultado = service.cancelar(agendamento.getId());

        assertEquals(StatusAgendamento.CANCELADO, resultado.getStatus());
        verify(agendamentoRepository).save(agendamento);
    }

    @Test
    void naoReativaAgendamentoQuandoClienteJaTemOutroAtivoParaMesmoVeiculo() {
        when(carroRepository.findByIdForUpdate(carro.getId())).thenReturn(Optional.of(carro));
        Agendamento cancelado = agendamentoDoCliente(
                cliente, LocalDate.now().plusDays(2).atTime(14, 0), StatusAgendamento.CANCELADO);
        cancelado.setId(41L);
        when(agendamentoRepository.findById(cancelado.getId())).thenReturn(Optional.of(cancelado));
        when(agendamentoRepository.existsByCliente_IdAndCarro_IdAndStatusInAndIdNot(
                cliente.getId(), carro.getId(),
                List.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.PENDENTE), cancelado.getId()))
                .thenReturn(true);

        assertThrows(AgendamentoConflitoException.class,
                () -> service.alterarStatus(cancelado.getId(), StatusAgendamento.CONFIRMADO));

        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void impedeClienteDeCancelarAgendamentoDeOutraPessoa() {
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        Usuario outroCliente = new Usuario("João", "joao@example.com", "senha");
        outroCliente.setId(12L);
        Agendamento agendamento = agendamentoDoCliente(
                outroCliente, LocalDateTime.now().plusDays(2), StatusAgendamento.CONFIRMADO);
        when(agendamentoRepository.findById(agendamento.getId())).thenReturn(Optional.of(agendamento));

        assertThrows(IllegalArgumentException.class, () -> service.cancelar(agendamento.getId()));

        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void impedeCancelarAgendamentoExpiradoOuJaCancelado() {
        when(sessaoService.usuarioLogado()).thenReturn(Optional.of(cliente));
        Agendamento expirado = agendamentoDoCliente(
                cliente, LocalDateTime.now().minusDays(1), StatusAgendamento.CONFIRMADO);
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(expirado));
        assertThrows(IllegalArgumentException.class, () -> service.cancelar(1L));

        Agendamento cancelado = agendamentoDoCliente(
                cliente, LocalDateTime.now().plusDays(1), StatusAgendamento.CANCELADO);
        when(agendamentoRepository.findById(2L)).thenReturn(Optional.of(cancelado));
        assertThrows(IllegalArgumentException.class, () -> service.cancelar(2L));

        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void disponibilidadeOcultaHorarioOcupadoERetornaListaVaziaParaVeiculoIndisponivel() {
        LocalDate data = LocalDate.now().plusDays(1);
        Agendamento ocupado = agendamentoDoCliente(
                cliente, data.atTime(14, 0), StatusAgendamento.CONFIRMADO);
        when(carroRepository.findById(carro.getId())).thenReturn(Optional.of(carro));
        when(agendamentoRepository
                .findByCarro_IdAndDataHoraLessThanAndDataHoraGreaterThanAndStatusIn(
                        any(), any(), any(), anyCollection()))
                .thenReturn(List.of(ocupado));

        List<java.time.LocalTime> horarios = service.horariosDisponiveis(carro.getId(), data);

        assertFalse(horarios.contains(data.atTime(14, 0).toLocalTime()));
        assertTrue(horarios.contains(data.atTime(14, 30).toLocalTime()));

        carro.setStatus(StatusCarro.INATIVO);
        assertTrue(service.horariosDisponiveis(carro.getId(), data).isEmpty());
    }

    private Agendamento agendamentoDoCliente(
            Usuario dono, LocalDateTime inicio, StatusAgendamento status) {
        Agendamento agendamento = new Agendamento();
        agendamento.setId((long) inicio.getDayOfMonth());
        agendamento.setCarro(carro);
        agendamento.setCliente(dono);
        agendamento.setDataHora(inicio);
        agendamento.setStatus(status);
        return agendamento;
    }
}
