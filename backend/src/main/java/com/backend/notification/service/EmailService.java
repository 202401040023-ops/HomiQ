
package com.backend.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendNotification(
            String to, String title, String message) {

        // Email configuration nahi hai to email skip karo.
        if (fromEmail == null || fromEmail.isBlank()) {
            System.out.println(
                    "Email not configured. Skipping email to: " + to
            );
            return;
        }

        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(fromEmail);
        email.setTo(to);
        email.setSubject(title);
        email.setText(message);

        mailSender.send(email);
    }
}
