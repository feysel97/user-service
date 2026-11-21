package com.microservice.userservice.service;

import com.microservice.userservice.dto.UserProfileResponse;
import com.microservice.userservice.dto.UserProfileUpdatedEvent;
import com.microservice.userservice.dto.UserUpdateRequest;
import com.microservice.userservice.entity.User;
import com.microservice.userservice.enums.UserStatus;
import com.microservice.userservice.event.NotificationEvent;
import com.microservice.userservice.exception.UserNotFoundException;
import com.microservice.userservice.publisher.NotificationEventPublisher;
import com.microservice.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final NotificationEventPublisher notificationEventPublisher;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.name}")
    private String userExchange;

    @Value("${rabbitmq.routing.profile-updated}")
    private String profileUpdatedRoutingKey;

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfileByUsername(String username) {
        User user = fetchUserByUsername(username);
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(String username, UserUpdateRequest request) {
        User user = fetchUserByUsername(username);

        // Update fields if they are provided
        if (request.firstName() != null) user.setFirstName(request.firstName());
        if (request.lastName() != null) user.setLastName(request.lastName());
        if (request.phoneNumber() != null) user.setPhoneNumber(request.phoneNumber());
        if (request.profilePictureUrl() != null) user.setProfilePictureUrl(request.profilePictureUrl());

        User updatedUser = userRepository.save(user);

        // Broadcast the update to the rest of the microservices
        UserProfileUpdatedEvent event = new UserProfileUpdatedEvent(
                updatedUser.getId(),
                updatedUser.getUsername(),
                updatedUser.getFirstName(),
                updatedUser.getLastName(),
                updatedUser.getPhoneNumber(),
                updatedUser.getProfilePictureUrl()
        );
        rabbitTemplate.convertAndSend(userExchange, profileUpdatedRoutingKey, event);

        return mapToResponse(updatedUser);
    }

    @Override
    @Transactional
    public void deactivateAccount(String username) {
        User user = fetchUserByUsername(username); // Assuming this throws if not found

        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);

        NotificationEvent event = NotificationEvent.builder()
                .eventType("ACCOUNT_DEACTIVATED")
                .email(user.getEmail())
                .username(user.getUsername())
                .metadata(java.util.Map.of("userId", user.getId()))
                .build();

        notificationEventPublisher.publishEvent("user.account.deactivated", event);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> searchUsers(String keyword, Pageable pageable) {
        Page<User> userPage = userRepository.searchUsersByKeyword(keyword, pageable);
        // Spring Data Page seamlessly maps Entity page to a DTO page!
        return userPage.map(this::mapToResponse);
    }

    private User fetchUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found with username: " + username));
    }

    // Helper method to map Entity to Record DTO
    private UserProfileResponse mapToResponse(User user) {
        return new UserProfileResponse(
                user.getUsername(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                user.getProfilePictureUrl(),
                user.getStatus(),
                user.getRoles(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}