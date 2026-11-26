package com.reusenet.waste;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "reusenet.events";
    public static final String STATUS_QUEUE = "waste.status";

    @Bean
    TopicExchange eventsExchange() { return new TopicExchange(EXCHANGE); }

    @Bean
    Queue statusQueue() { return new Queue(STATUS_QUEUE, true); }

    @Bean
    Binding statusBinding(Queue statusQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(statusQueue).to(eventsExchange).with("pickup.status.changed");
    }

    /** JSON on the wire; INFERRED lets each service use its own event classes. */
    @Bean
    MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter c = new Jackson2JsonMessageConverter();
        c.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return c;
    }
}
