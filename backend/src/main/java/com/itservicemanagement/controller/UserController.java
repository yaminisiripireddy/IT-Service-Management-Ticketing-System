package com.itservicemanagement.controller;
import com.itservicemanagement.dto.ProfileRoleChangeRequest;
import com.itservicemanagement.dto.ProfileVerifyOtpRequest;
import com.itservicemanagement.dto.UpdateProfileRequest;
import com.itservicemanagement.dto.UserResponse;
import com.itservicemanagement.enums.Role;
import com.itservicemanagement.service.ProfileVerificationService;
import com.itservicemanagement.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ProfileVerificationService profileVerificationService;

    public UserController(
            UserService userService,
            ProfileVerificationService profileVerificationService) {

        this.userService = userService;
        this.profileVerificationService = profileVerificationService;
    }

    // =========================================================
    // ADMIN USER MANAGEMENT
    // =========================================================

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

    @GetMapping("/agents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAgents() {

        return ResponseEntity.ok(
                userService.getUsersByRole(Role.SUPPORT_AGENT)
        );
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateRole(
            @PathVariable Long id,
            @RequestParam Role role) {

        return ResponseEntity.ok(
                userService.updateRole(id, role)
        );
    }

    // =========================================================
    // MY PROFILE
    // =========================================================

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.getMyProfile(
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // VERIFIED PROFILE UPDATE
    // =========================================================

    @PostMapping("/me/verification")
    public ResponseEntity<String> startProfileVerification(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                profileVerificationService.startProfileUpdate(
                        request,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // VERIFY EMAIL OTP
    // =========================================================

    @PostMapping("/me/verification/email")
    public ResponseEntity<String> verifyProfileEmail(
            @Valid @RequestBody ProfileVerifyOtpRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                profileVerificationService.verifyEmailChange(
                        authentication.getName(),
                        request.otp()
                )
        );
    }
        // =========================================================
        // CHANGE MY ROLE
        // ADMIN CODE REQUIRED
        // =========================================================

        @PutMapping("/me/role")
        public ResponseEntity<UserResponse> changeMyRole(
                @Valid @RequestBody ProfileRoleChangeRequest request,
                Authentication authentication) {

        return ResponseEntity.ok(
                userService.changeMyRole(
                        request,
                        authentication.getName()
                )
        );
        }
}