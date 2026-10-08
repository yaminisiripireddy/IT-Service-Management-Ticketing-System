package com.itservicemanagement.service;

import com.itservicemanagement.dto.UpdateProfileRequest;
import com.itservicemanagement.entity.User;
import com.itservicemanagement.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProfileVerificationService {

    private final UserRepository userRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<Long, PendingProfileChange> pendingChanges =
            new ConcurrentHashMap<>();

    public ProfileVerificationService(
            UserRepository userRepository,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    // =========================================================
    // START PROFILE UPDATE
    // =========================================================

    public String startProfileUpdate(
            UpdateProfileRequest request,
            String currentEmail) {

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        String newName = request.name().trim();
        String newEmail = request.email().trim();
        String newMobile = request.mobileNumber().trim();

        boolean emailChanged =
                !user.getEmail().equalsIgnoreCase(newEmail);

        boolean mobileChanged =
                !user.getMobileNumber().equals(newMobile);

        // =====================================================
        // VALIDATE MOBILE NUMBER
        // Mobile changes DO NOT require OTP
        // =====================================================

        if (!newMobile.matches("\\d{10}")) {
            throw new IllegalArgumentException(
                    "Mobile number must contain exactly 10 digits"
            );
        }

        // Check whether another account already uses this number
        if (mobileChanged) {

            userRepository.findByMobileNumber(newMobile)
                    .ifPresent(existingUser -> {

                        if (!existingUser.getId().equals(user.getId())) {
                            throw new IllegalArgumentException(
                                    "Mobile number is already registered"
                            );
                        }
                    });
        }

        // =====================================================
        // EMAIL VALIDATION
        // =====================================================

        if (emailChanged) {

            userRepository.findByEmail(newEmail)
                    .ifPresent(existingUser -> {

                        if (!existingUser.getId().equals(user.getId())) {
                            throw new IllegalArgumentException(
                                    "Email address is already registered"
                            );
                        }
                    });
        }

        // =====================================================
        // NO EMAIL CHANGE
        //
        // Name + mobile can be saved directly.
        // NO OTP required.
        // =====================================================

        if (!emailChanged) {

            user.setName(newName);
            user.setMobileNumber(newMobile);

            userRepository.save(user);

            pendingChanges.remove(user.getId());

            return "Profile updated successfully";
        }

        // =====================================================
        // EMAIL CHANGED
        //
        // Email requires OTP.
        // Mobile can also change at the same time.
        // Both will be saved after email verification.
        // =====================================================

        String emailOtp = generateOtp();

        LocalDateTime emailOtpExpiry =
                LocalDateTime.now().plusMinutes(5);

        PendingProfileChange pending =
                new PendingProfileChange(
                        newName,
                        newEmail,
                        newMobile,
                        emailOtp,
                        emailOtpExpiry
                );

        pendingChanges.put(user.getId(), pending);

        try {

            emailService.sendOtpEmail(
                    newEmail,
                    emailOtp,
                    "Profile Email Change"
            );

        } catch (Exception e) {

            pendingChanges.remove(user.getId());

            throw new IllegalArgumentException(
                    "Unable to send OTP email. Please try again."
            );
        }

        return "Verification OTP sent to the new email address";
    }

    // =========================================================
    // VERIFY EMAIL CHANGE
    // =========================================================

    public String verifyEmailChange(
            String currentEmail,
            String otp) {

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        PendingProfileChange pending =
                pendingChanges.get(user.getId());

        if (pending == null) {

            throw new IllegalArgumentException(
                    "No pending profile change found"
            );
        }

        if (pending.emailOtp() == null) {

            throw new IllegalArgumentException(
                    "No email verification is required"
            );
        }

        if (pending.emailOtpExpiry() == null ||
                LocalDateTime.now().isAfter(
                        pending.emailOtpExpiry())) {

            pendingChanges.remove(user.getId());

            throw new IllegalArgumentException(
                    "OTP has expired. Please start the profile update again."
            );
        }

        if (!pending.emailOtp().equals(otp.trim())) {

            throw new IllegalArgumentException(
                    "Invalid OTP"
            );
        }

        // =====================================================
        // CHECK EMAIL AGAIN BEFORE SAVING
        // =====================================================

        userRepository.findByEmail(pending.newEmail())
                .ifPresent(existingUser -> {

                    if (!existingUser.getId().equals(user.getId())) {

                        throw new IllegalArgumentException(
                                "Email address is already registered"
                        );
                    }
                });

        // =====================================================
        // CHECK MOBILE AGAIN BEFORE SAVING
        // =====================================================

        userRepository.findByMobileNumber(pending.newMobile())
                .ifPresent(existingUser -> {

                    if (!existingUser.getId().equals(user.getId())) {

                        throw new IllegalArgumentException(
                                "Mobile number is already registered"
                        );
                    }
                });

        // =====================================================
        // SAVE EVERYTHING AFTER EMAIL OTP
        // =====================================================

        user.setName(pending.newName());
        user.setEmail(pending.newEmail());
        user.setMobileNumber(pending.newMobile());

        userRepository.save(user);

        pendingChanges.remove(user.getId());

        return "Email verified and profile updated successfully";
    }

    // =========================================================
    // GENERATE OTP
    // =========================================================

    private String generateOtp() {

        return String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );
    }

    // =========================================================
    // PENDING PROFILE CHANGE
    // =========================================================

    private record PendingProfileChange(
            String newName,
            String newEmail,
            String newMobile,
            String emailOtp,
            LocalDateTime emailOtpExpiry
    ) {}
}