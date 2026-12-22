
package com.itservicemanagement.service;

import com.itservicemanagement.exception.ResourceNotFoundException;

import com.itservicemanagement.dto.ProfileRoleChangeRequest;
import com.itservicemanagement.dto.UserResponse;
import com.itservicemanagement.entity.User;
import com.itservicemanagement.enums.Role;
import com.itservicemanagement.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    @Value("${app.admin.registration-code}")
    private String adminRegistrationCode;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // =========================================================
    // GET ALL USERS
    // =========================================================

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET USERS BY ROLE
    // =========================================================

    public List<UserResponse> getUsersByRole(Role role) {
        return userRepository.findByRole(role)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET USER BY ID
    // =========================================================

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return toResponse(user);
    }

    // =========================================================
    // UPDATE USER ROLE BY USER ID
    // =========================================================

    public UserResponse updateRole(Long id, Role role) {
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        user.setRole(role);

        return toResponse(userRepository.save(user));
    }

    // =========================================================
    // CHANGE LOGGED-IN USER'S ROLE
    // Admin code is required only when changing to ADMIN.
    // =========================================================

    @Transactional
    public UserResponse changeMyRole(
            ProfileRoleChangeRequest request,
            String currentEmail) {

        User user = getUserByEmail(currentEmail);
        Role requestedRole = request.role();

        // Validate the admin code only when requesting ADMIN.
        // Support agent access can only be granted by an admin.
        if (requestedRole == Role.SUPPORT_AGENT
                && user.getRole() != Role.SUPPORT_AGENT) {
            throw new IllegalArgumentException(
                    "Ask an admin to grant the Support Agent role");
        }

        if (requestedRole == Role.ADMIN) {

            String suppliedCode = request.adminCode();

            if (suppliedCode == null
                    || suppliedCode.isBlank()
                    || adminRegistrationCode == null
                    || adminRegistrationCode.isBlank()
                    || !suppliedCode.trim()
                            .equals(adminRegistrationCode.trim())) {

                throw new IllegalArgumentException(
                        "Invalid or missing Admin verification code");
            }

            // Allow only one Admin account.
            if (user.getRole() != Role.ADMIN
                    && !userRepository
                            .findByRole(Role.ADMIN)
                            .isEmpty()) {

                throw new IllegalArgumentException(
                        "An Admin account already exists");
            }
        }

        user.setRole(requestedRole);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    // =========================================================
    // GET LOGGED-IN USER PROFILE
    // =========================================================

    @Transactional(readOnly = true)
    public UserResponse getMyProfile(String email) {
        User user = getUserByEmail(email);
        return toResponse(user);
    }

    // =========================================================
    // FIND USER BY EMAIL
    // =========================================================

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // =========================================================
    // CONVERT USER ENTITY TO RESPONSE
    // =========================================================

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole().name(),
                user.getCreatedAt()
        );
    }
}