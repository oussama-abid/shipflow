package dev.shipflow.notification.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "shipflow.events";
    public static final String QUEUE_NAME = "notification.shipment-status-changed";
    public static final String ROUTING_KEY = "shipment.status.changed";


    @Bean
    public Queue statusChangedQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    @Bean
    public TopicExchange shipflowEventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Binding statusChangedBinding(Queue queue, TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }


}
