package com.itservicemanagement.service;
import com.itservicemanagement.dto.ProfileRoleChangeRequest;
import com.itservicemanagement.dto.UpdateProfileRequest;
import com.itservicemanagement.dto.UserResponse;
import com.itservicemanagement.entity.User;
import com.itservicemanagement.enums.Role;
import com.itservicemanagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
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
    // ADMIN ONLY
    // =========================================================

    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET USERS BY ROLE
    // ADMIN ONLY
    // =========================================================

    public List<UserResponse> getUsersByRole(Role role) {

        return userRepository.findByRole(role)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET USER BY ID
    // ADMIN ONLY
    // =========================================================

    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        return toResponse(user);
    }

    // =========================================================
    // UPDATE USER ROLE
    // ADMIN ONLY
    // =========================================================

    public UserResponse updateRole(Long id, Role role) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        user.setRole(role);

        return toResponse(
                userRepository.save(user)
        );
    }
        // =========================================================
        // CHANGE MY ROLE
        // ADMIN CODE REQUIRED
        // =========================================================

        @Transactional
        public UserResponse changeMyRole(
                ProfileRoleChangeRequest request,
                String currentEmail) {

        User user = getUserByEmail(currentEmail);

        Role requestedRole = request.role();

        // -----------------------------------------------------
        // ADMIN CODE IS REQUIRED FOR ROLE CHANGE
        // -----------------------------------------------------

        if (!request.adminCode().equals(adminRegistrationCode)) {
                throw new IllegalArgumentException(
                        "Invalid Admin code"
                );
        }

        // -----------------------------------------------------
        // ONLY ONE ADMIN ACCOUNT
        // -----------------------------------------------------

        if (requestedRole == Role.ADMIN &&
                user.getRole() != Role.ADMIN &&
                !userRepository.findByRole(Role.ADMIN).isEmpty()) {

                throw new IllegalArgumentException(
                        "An Admin account already exists"
                );
        }

        // -----------------------------------------------------
        // UPDATE ROLE
        // -----------------------------------------------------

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
    // UPDATE LOGGED-IN USER PROFILE
    //
    // Allowed here:
    // - Name
    // - Email (verification will be handled separately)
    // - Mobile number (verification will be handled separately)
    //
    // NOT allowed here:
    // - Password
    // - Role
    //
    // IMPORTANT:
    // This method should only update fields after the required
    // email/mobile verification has already been completed.
    // =========================================================

    @Transactional
    public UserResponse updateMyProfile(
            UpdateProfileRequest request,
            String currentEmail) {

        User user = getUserByEmail(currentEmail);

        String newName = request.name().trim();
        String newEmail = request.email().trim();
        String newMobile = request.mobileNumber().trim();

        // -----------------------------------------------------
        // UPDATE NAME
        // -----------------------------------------------------

        user.setName(newName);

        // -----------------------------------------------------
        // EMAIL
        // -----------------------------------------------------
        //
        // We do NOT silently change the email here.
        //
        // If the email is different, the controller/service flow
        // must first verify the new email using OTP.
        //
        // For now, reject an unverified email change.
        // -----------------------------------------------------

        if (!user.getEmail().equalsIgnoreCase(newEmail)) {

            throw new IllegalArgumentException(
                    "Email change requires verification"
            );
        }

        // -----------------------------------------------------
        // MOBILE NUMBER
        // -----------------------------------------------------
        //
        // Same principle:
        // A changed mobile number must be verified first.
        // -----------------------------------------------------

        if (!user.getMobileNumber().equals(newMobile)) {

            throw new IllegalArgumentException(
                    "Mobile number change requires verification"
            );
        }

        // -----------------------------------------------------
        // SAVE
        // -----------------------------------------------------

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    // =========================================================
    // FIND USER BY EMAIL
    // =========================================================

    private User getUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );
    }

    // =========================================================
    // CONVERT ENTITY -> RESPONSE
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