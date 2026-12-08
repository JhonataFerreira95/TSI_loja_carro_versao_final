package br.org.edu.ifrn.LojaCarro.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.rabbitmq.audit-logs.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMqConfig {

    @Bean
    Queue auditLogQueue(@Value("${app.rabbitmq.audit-logs.queue:lojacarro.logs}") String queueName) {
        return new Queue(queueName, true);
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
