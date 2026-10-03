package com.microservice.userservice.listener;

import com.microservice.userservice.entity.User;
import com.microservice.userservice.enums.UserStatus;
import com.microservice.userservice.event.UserRegisteredEvent;
import com.microservice.userservice.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lombok.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Data
@Component
public class UserEventListener {

    private static final Logger logger = LoggerFactory.getLogger(UserEventListener.class);
    private final UserRepository userRepository;

    public UserEventListener(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @RabbitListener(queues = "user-registration-queue")
    @Transactional
    public void handleUserRegisteredEvent(UserRegisteredEvent event) {
        User newUser = User.builder()
                .id(event.getUserId())
                .username(event.getUsername())
                .email(event.getEmail())
                .firstName(event.getUsername())
                .lastName("User")
                .status(UserStatus.ACTIVE)
                .build();

        userRepository.save(newUser);
    }
}