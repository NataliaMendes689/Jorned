package br.com.alura.reservasalas.bookings.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class MessagingConfig {

    public static final String RABBIT_EXCHANGE = "reservas.ex";
    public static final String RABBIT_QUEUE = "reservas.notificacoes";
    public static final String RABBIT_ROUTING_KEY = "reserva.criada";
    public static final String KAFKA_TOPIC = "reservas.analise";

    @Bean
    public Jackson2JsonMessageConverter rabbitMessageConverter() {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter rabbitMessageConverter
    ) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(rabbitMessageConverter);
        return template;
    }

    @Bean
    public DirectExchange reservasExchange() {
        return ExchangeBuilder.directExchange(RABBIT_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue notificacoesQueue() {
        return QueueBuilder.durable(RABBIT_QUEUE).build();
    }

    @Bean
    public Binding notificacoesBinding() {
        return BindingBuilder.bind(notificacoesQueue()).to(reservasExchange()).with(RABBIT_ROUTING_KEY);
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true", matchIfMissing = true)
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true", matchIfMissing = true)
    public ApplicationListener<ApplicationReadyEvent> rabbitInitializer(RabbitAdmin rabbitAdmin) {
        return event -> rabbitAdmin.initialize();
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true", matchIfMissing = true)
    public NewTopic reservasAnaliseTopic() {
        return TopicBuilder.name(KAFKA_TOPIC).partitions(1).replicas(1).build();
    }
}
