package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.model.LogAuditoriaEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LogAuditoriaPublisher {

    private static final Logger logger = LoggerFactory.getLogger(LogAuditoriaPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String queueName;
    private final boolean enabled;

    public LogAuditoriaPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.audit-logs.queue:lojacarro.logs}") String queueName,
            @Value("${app.rabbitmq.audit-logs.enabled:true}") boolean enabled) {
        this.rabbitTemplate = rabbitTemplate;
        this.queueName = queueName;
        this.enabled = enabled;
    }

    public void publicar(String acao, String entidade) {
        if (!enabled) {
            return;
        }

        LogAuditoriaEvento evento = new LogAuditoriaEvento(acao, entidade, LocalDateTime.now());
        try {
            rabbitTemplate.convertAndSend(queueName, evento);
        } catch (AmqpException exception) {
            logger.error("Falha ao publicar evento de auditoria na fila {}", queueName, exception);
        }
    }
}
