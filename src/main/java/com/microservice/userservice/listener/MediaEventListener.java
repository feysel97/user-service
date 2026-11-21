package com.microservice.userservice.listener;

import com.microservice.userservice.dto.FileUploadEvent;
import com.microservice.userservice.dto.UserUpdateRequest;
import com.microservice.userservice.service.UserService;
import com.microservice.userservice.service.UserServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MediaEventListener {

    private final UserServiceImpl userService; // Inject your UserService

    public MediaEventListener(UserServiceImpl userService) {
        this.userService = userService;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "${rabbitmq.queue.media-events}", durable = "true"),
            exchange = @Exchange(value = "${rabbitmq.exchange.media}", type = "topic"),
            key = "${rabbitmq.routing.file-uploaded}"
    ))
    public void handleFileUploadEvent(FileUploadEvent event) {
        log.info("User-Service updating avatar for user: {}", event.username());

        // Construct the frontend-accessible URL (Update port if needed)
        String fileUrl = "http://localhost:8080/api/v1/media/url/" + event.filename();

        // Use your existing UserUpdateRequest record
        UserUpdateRequest updateRequest = new UserUpdateRequest(null, null, null, fileUrl);
        userService.updateProfile(event.username(), updateRequest);

        log.info("-> Successfully saved new profile picture URL to database.");
    }
}