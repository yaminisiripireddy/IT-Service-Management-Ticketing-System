package com.itservicemanagement.service;

import org.springframework.beans.factory.annotation.Value;

import com.itservicemanagement.dto.*;
import com.itservicemanagement.entity.User;
import com.itservicemanagement.enums.Role;
import com.itservicemanagement.repository.UserRepository;
import com.itservicemanagement.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.security.SecureRandom;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;

    @Value("${app.admin.registration-code}")
    private String adminRegistrationCode;

    /*
     * Temporary storage for registrations that have not completed
     * OTP verification yet.
     *
     * Key   = email
     * Value = registration details + OTP + expiry time
     *
     * IMPORTANT:
     * The User entity is NOT stored in PostgreSQL until OTP
     * verification succeeds.
     */
    private static final int MAX_OTP_ATTEMPTS = 5;
    private final SecureRandom secureRandom = new SecureRandom();
    // Wrong attempts per OTP; a new OTP starts again from zero.
    private final Map<String, Integer> otpAttempts = new ConcurrentHashMap<>();

    private final Map<String, PendingRegistration> pendingRegistrations =
            new ConcurrentHashMap<>();

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
    }


    // ============================================================
    // REGISTER / SEND OTP
    // ============================================================

    public String register(RegisterRequest request) {

        // Check password confirmation.
        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException(
                    "Passwords do not match"
            );
        }

        // Check whether email is already registered.
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException(
                    "Email already registered"
            );
        }

        // Check whether mobile number is already registered.
        if (userRepository.existsByMobileNumber(request.mobileNumber())) {
            throw new IllegalArgumentException(
                    "Mobile number already registered"
            );
        }

        // Check selected role.
        Role requestedRole = request.role();

        if (requestedRole == null) {
            throw new IllegalArgumentException(
                    "Please select a role"
            );
        }


        if (requestedRole == Role.SUPPORT_AGENT) {
            throw new IllegalArgumentException(
                    "Register as Employee, then ask an admin for Support Agent access");
        }

        // ========================================================
        // ADMIN REGISTRATION VALIDATION
        // ========================================================

        if (requestedRole == Role.ADMIN) {

            if (request.adminCode() == null ||
                    !request.adminCode().equals(adminRegistrationCode)) {

                throw new IllegalArgumentException(
                        "Invalid Admin registration code"
                );
            }

            // Only one ADMIN account is allowed.
            if (!userRepository.findByRole(Role.ADMIN).isEmpty()) {

                throw new IllegalArgumentException(
                        "An Admin account already exists"
                );
            }
        }


        // ========================================================
        // GENERATE OTP
        // ========================================================

        String otp = generateOtp();

        LocalDateTime expiry =
                LocalDateTime.now().plusMinutes(5);


        /*
         * Store registration temporarily.
         *
         * NO User object is created.
         * NO database INSERT happens here.
         */
        PendingRegistration pending =
                new PendingRegistration(
                        request.name(),
                        request.email(),
                        request.mobileNumber(),
                        request.password(),
                        requestedRole,
                        otp,
                        expiry
                );

        pendingRegistrations.put(
                request.email(),
                pending
        );


        // ========================================================
        // SEND OTP EMAIL
        // ========================================================

        try {

            emailService.sendOtpEmail(
                    request.email(),
                    otp,
                    "Account Registration"
            );

        } catch (Exception e) {

            // Email failed, so remove the pending registration.
            pendingRegistrations.remove(request.email());

            throw new IllegalArgumentException(
                    "Unable to send OTP email. Please try again."
            );
        }


        return "OTP sent successfully to your email.";
    }


    // ============================================================
    // RESEND VERIFICATION OTP
    // ============================================================

    public String resendVerification(String email) {

        PendingRegistration pending =
                pendingRegistrations.get(email);

        if (pending == null) {

            throw new IllegalArgumentException(
                    "No pending registration found for this email"
            );
        }


        // Generate a new OTP.
        String newOtp = generateOtp();

        LocalDateTime newExpiry =
                LocalDateTime.now().plusMinutes(5);


        // Create updated pending registration.
        PendingRegistration updated =
                new PendingRegistration(
                        pending.name(),
                        pending.email(),
                        pending.mobileNumber(),
                        pending.password(),
                        pending.role(),
                        newOtp,
                        newExpiry
                );


        // Update temporary registration.
        pendingRegistrations.put(
                email,
                updated
        );


        try {

            emailService.sendOtpEmail(
                    email,
                    newOtp,
                    "Account Verification"
            );

        } catch (Exception e) {

            // Restore previous pending registration if email fails.
            pendingRegistrations.put(
                    email,
                    pending
            );

            throw new IllegalArgumentException(
                    "Unable to send OTP email. Please try again."
            );
        }


        return "Verification OTP sent successfully.";
    }


    // ============================================================
    // VERIFY REGISTRATION OTP
    // ============================================================

    public AuthResponse verifyRegistration(
            VerifyOtpRequest request) {


        // Find temporary registration.
        PendingRegistration pending =
                pendingRegistrations.get(request.email());


        if (pending == null) {

            throw new IllegalArgumentException(
                    "Registration not found or already completed"
            );
        }


        // Check OTP.
        validateOtp(
                pending.otp(),
                pending.otpExpiry(),
                request.otp()
        );


        // ========================================================
        // CHECK DUPLICATES AGAIN
        // ========================================================

        /*
         * This second check protects against another account
         * being created with the same email/mobile while this
         * registration was waiting for OTP verification.
         */

        if (userRepository.existsByEmail(pending.email())) {

            pendingRegistrations.remove(request.email());

            throw new IllegalArgumentException(
                    "Email already registered"
            );
        }

        if (userRepository.existsByMobileNumber(
                pending.mobileNumber())) {

            pendingRegistrations.remove(request.email());

            throw new IllegalArgumentException(
                    "Mobile number already registered"
            );
        }


        // ========================================================
        // CREATE USER ONLY AFTER OTP IS CORRECT
        // ========================================================

        User user = User.builder()
                .name(pending.name())
                .email(pending.email())
                .mobileNumber(pending.mobileNumber())
                .password(
                        passwordEncoder.encode(
                                pending.password()
                        )
                )
                .role(pending.role())
                .verified(true)
                .verificationOtp(null)
                .otpExpiry(null)
                .build();


        // NOW the user is finally saved.
        userRepository.save(user);


        // Remove temporary registration.
        pendingRegistrations.remove(
                request.email()
        );


        // Generate JWT and log the user in.
        return createAuthResponse(user);
    }


    // ============================================================
    // LOGIN
    // ============================================================

    public AuthResponse login(LoginRequest request) {

        User user = findUser(request.email());

        // User must verify email before login.
        if (!user.isVerified()) {
            throw new IllegalArgumentException(
                    "Please verify your account before login"
            );
        }

        // Check password.
        if (!passwordEncoder.matches(
                request.password(),
                user.getPassword())) {

            throw new IllegalArgumentException(
                    "Invalid email or password"
            );
        }

        return createAuthResponse(user);
    }


    // ============================================================
    // FORGOT PASSWORD
    // ============================================================

    public String forgotPassword(
            ForgotPasswordRequest request) {

        User user = findUser(request.email());

        String otp = generateOtp();

        user.setResetOtp(otp);

        user.setResetOtpExpiry(
                LocalDateTime.now().plusMinutes(5)
        );


        /*
         * Send email first.
         *
         * The database is updated only after email sending
         * succeeds.
         */
        emailService.sendOtpEmail(
                user.getEmail(),
                otp,
                "Password Reset"
        );

        userRepository.save(user);

        return "Password reset OTP sent.";
    }


    // ============================================================
    // RESET PASSWORD
    // ============================================================

    public String resetPassword(
            ResetPasswordRequest request) {

        if (!request.newPassword().equals(
                request.confirmPassword())) {

            throw new IllegalArgumentException(
                    "Passwords do not match"
            );
        }

        User user = findUser(request.email());

        // Validate password-reset OTP.
        validateOtp(
                user.getResetOtp(),
                user.getResetOtpExpiry(),
                request.otp()
        );

        // Encrypt the new password.
        user.setPassword(
                passwordEncoder.encode(
                        request.newPassword()
                )
        );

        // Remove used OTP.
        user.setResetOtp(null);
        user.setResetOtpExpiry(null);

        userRepository.save(user);

        return "Password reset successful. You can now login.";
    }


    // ============================================================
    // FIND USER
    // ============================================================

    private User findUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"
                        )
                );
    }


    // ============================================================
    // VALIDATE OTP
    // ============================================================

    private void validateOtp(
            String savedOtp,
            LocalDateTime expiry,
            String enteredOtp) {

        if (savedOtp == null || expiry == null) {

            throw new IllegalArgumentException(
                    "OTP not found"
            );
        }

        if (LocalDateTime.now().isAfter(expiry)) {

            throw new IllegalArgumentException(
                    "OTP has expired"
            );
        }

        if (otpAttempts.getOrDefault(savedOtp + expiry, 0) >= MAX_OTP_ATTEMPTS) {
            throw new IllegalArgumentException(
                    "Too many wrong attempts. Request a new OTP."
            );
        }

        if (!savedOtp.equals(enteredOtp)) {
            otpAttempts.merge(savedOtp + expiry, 1, Integer::sum);

            throw new IllegalArgumentException(
                    "Invalid OTP"
            );
        }
    }


    // ============================================================
    // GENERATE OTP
    // ============================================================

    private String generateOtp() {

        return String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );
    }


    // ============================================================
    // CREATE JWT RESPONSE
    // ============================================================

    private AuthResponse createAuthResponse(User user) {

        String token =
                jwtService.generateToken(
                        user.getEmail(),
                        user.getRole().name()
                );

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }


    // ============================================================
    // PENDING REGISTRATION
    // ============================================================

    /*
     * Temporary object used while the user is waiting
     * for OTP verification.
     *
     * This is NOT a database entity.
     */
    private record PendingRegistration(
            String name,
            String email,
            String mobileNumber,
            String password,
            Role role,
            String otp,
            LocalDateTime otpExpiry
    ) {
    }
}