package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.model.LogAuditoriaEvento;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.ArgumentCaptor;

class LogAuditoriaPublisherTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void publicaSomenteAcaoEntidadeEDataSemDetalhesDoUsuario() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        LogAuditoriaPublisher publisher = new LogAuditoriaPublisher(rabbitTemplate, "lojacarro.logs", true);
        ArgumentCaptor<Object> eventoCaptor = ArgumentCaptor.forClass(Object.class);

        publisher.publicar("LOGIN", "Usuario");

        verify(rabbitTemplate).convertAndSend(eq("lojacarro.logs"), eventoCaptor.capture());
        assertThat(eventoCaptor.getValue()).isInstanceOf(LogAuditoriaEvento.class);
        JsonNode mensagem = objectMapper.valueToTree(eventoCaptor.getValue());
        assertThat(mensagem.size()).isEqualTo(3);
        assertThat(mensagem.get("acao").asText()).isEqualTo("LOGIN");
        assertThat(mensagem.get("entidade").asText()).isEqualTo("Usuario");
        assertThat(mensagem.hasNonNull("dataHora")).isTrue();
    }

    @Test
    void naoPublicaQuandoIntegracaoEstaDesabilitada() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        LogAuditoriaPublisher publisher = new LogAuditoriaPublisher(rabbitTemplate, "lojacarro.logs", false);

        publisher.publicar("LOGIN", "Usuario");

        verifyNoInteractions(rabbitTemplate);
    }
}
