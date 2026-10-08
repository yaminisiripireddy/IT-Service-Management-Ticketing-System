package com.itservicemanagement.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(
            String email,
            String otp,
            String purpose) {

        // Create the email.
        SimpleMailMessage message = new SimpleMailMessage();

        // Gmail account that sends the email.
        message.setFrom(senderEmail);

        // User's email address.
        message.setTo(email);

        // Email subject.
        message.setSubject(
                "IT Service Management - " + purpose + " OTP"
        );

        // Email body.
        message.setText(
                "Hello,\n\n" +
                "Your OTP for " + purpose + " is:\n\n" +
                otp + "\n\n" +
                "This OTP is valid for 5 minutes.\n\n" +
                "Please do not share this OTP with anyone.\n\n" +
                "Regards,\n" +
                "IT Service Management System"
        );

        // ACTUALLY SEND THE EMAIL.
        mailSender.send(message);

        System.out.println("OTP email sent successfully to: " + email);
    }
}