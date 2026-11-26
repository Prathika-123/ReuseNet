package com.reusenet.collection;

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
    public static final String REQUEST_QUEUE = "collection.requests";

    @Bean
    TopicExchange eventsExchange() { return new TopicExchange(EXCHANGE); }

    @Bean
    Queue requestQueue() { return new Queue(REQUEST_QUEUE, true); }

    @Bean
    Binding requestBinding(Queue requestQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(requestQueue).to(eventsExchange).with("waste.request.created");
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter c = new Jackson2JsonMessageConverter();
        c.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return c;
    }
}
