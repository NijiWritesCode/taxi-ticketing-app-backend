package com.busgo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RabbitMQConfig {

    public static final String EXCHANGE        = "busgo.notifications";
    public static final String BOOKING_QUEUE   = "booking.confirmed";
    public static final String PAYMENT_QUEUE   = "payment.success";
    public static final String REMINDER_QUEUE  = "trip.reminder";
    public static final String DEAD_LETTER_Q   = "notifications.dlq";
    public static final String DEAD_LETTER_EX  = "busgo.dlx";

    @Bean TopicExchange notificationsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean DirectExchange dlxExchange() {
        return new DirectExchange(DEAD_LETTER_EX, true, false);
    }

    @Bean
    Queue bookingConfirmedQueue() {
        return QueueBuilder.durable(BOOKING_QUEUE)
            .withArgument("x-dead-letter-exchange", DEAD_LETTER_EX)
            .withArgument("x-dead-letter-routing-key", DEAD_LETTER_Q)
            .withArgument("x-message-ttl", 86400000)   // 24h TTL on messages
            .build();
    }

    @Bean Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_Q).build();
    }

    @Bean Binding bookingBinding() {
        return BindingBuilder.bind(bookingConfirmedQueue())
            .to(notificationsExchange())
            .with("booking.confirmed");
    }

    @Bean
    MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(converter);
        template.setMandatory(true);
        return template;
    }
}
