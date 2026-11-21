package com.microservice.userservice.listener;

import com.microservice.userservice.entity.User;
import com.microservice.userservice.enums.UserStatus;
import com.microservice.userservice.event.NotificationEvent;
import com.microservice.userservice.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserEventListener {

    private static final Logger logger = LoggerFactory.getLogger(UserEventListener.class);
    private final UserRepository userRepository;

    public UserEventListener(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @RabbitListener(queues = "user-registration-queue")
    @Transactional
    public void handleNotificationEvent(NotificationEvent event) {
        if ("USER_REGISTERED".equals(event.getEventType())) {
            logger.info("Handling USER_REGISTERED event for email: {}", event.getEmail());

            // Safely extract the userId from the metadata map
            Number idNumber = (Number) event.getMetadata().get("userId");
            if (idNumber == null) {
                logger.error("Failed to process event: userId missing from metadata");
                return;
            }

            Long userId = idNumber.longValue();

            User newUser = User.builder()
                    .id(userId)
                    .username(event.getUsername())
                    .email(event.getEmail())
                    .firstName(event.getUsername())
                    .lastName("User")
                    .status(UserStatus.ACTIVE)
                    .build();



            userRepository.save(newUser);
            logger.info("Successfully created local user profile for userId: {}", userId);
        } else {
            // Ignore other events like PASSWORD_RESET that user-service doesn't care about
            logger.debug("Ignored event type: {}", event.getEventType());
        }
    }
}