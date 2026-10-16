package com.microservice.userservice.publisher;

import com.microservice.userservice.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.name}")
    private String exchangeName;

    public void publishEvent(String routingKey, NotificationEvent event) {
        log.info("Publishing {} for email: {} with routing key: {}",
                event.getEventType(), event.getEmail(), routingKey);
        rabbitTemplate.convertAndSend(exchangeName, routingKey, event);
    }
}
