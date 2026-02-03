package com.fxcom.logistics.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration for event queue
 * Configured for CloudAMQP with direct exchange
 */
@Configuration
public class RabbitMQConfig {
    
    @Value("${app.queue.exchange:create-order}")
    private String exchangeName;
    
    @Value("${app.queue.queue.order.created:createOrder}")
    private String orderCreatedQueue;
    
    @Value("${app.queue.routing-key.order.created:green}")
    private String orderCreatedRoutingKey;
    
    /**
     * JSON message converter for RabbitMQ with proper serialization support
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        return converter;
    }
    
    /**
     * RabbitTemplate with JSON converter
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
    
    /**
     * Direct exchange for routing messages (as configured in CloudAMQP)
     */
    @Bean
    public DirectExchange createOrderExchange() {
        return new DirectExchange(exchangeName, true, false);
    }
    
    /**
     * Queue for order created events (as configured in CloudAMQP)
     */
    @Bean
    public Queue createOrderQueue() {
        return QueueBuilder.durable(orderCreatedQueue).build();
    }
    
    /**
     * Binding: createOrder queue -> create-order exchange with routing key "green"
     */
    @Bean
    public Binding createOrderBinding() {
        return BindingBuilder
            .bind(createOrderQueue())
            .to(createOrderExchange())
            .with(orderCreatedRoutingKey);
    }
}
