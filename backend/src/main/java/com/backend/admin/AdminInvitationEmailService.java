package com.backend.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class AdminInvitationEmailService {

    private final JavaMailSender mailSender;
    private final String fromEmail;
    private final String frontendBaseUrl;

    public AdminInvitationEmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:}") String fromEmail,
            @Value("${app.frontend.base-url:http://localhost:5173}")
            String frontendBaseUrl) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public void sendInvitation(String email, String token) {
        if (fromEmail == null || fromEmail.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_USERNAME is required to send admin invitations");
        }

        String acceptanceUrl = frontendBaseUrl.replaceAll("/+$", "")
                + "/admin/invitation/" + token;
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(email);
            helper.setSubject("Invitation to become a HomiQ Administrator");
            helper.setText(
                    "Hello,\n\n"
                            + "You have been invited to become a HomiQ Administrator.\n"
                            + "Open the secure link below to complete your profile:\n\n"
                            + acceptanceUrl + "\n\n"
                            + "This invitation expires in 24 hours and can be used once.\n"
                            + "If you did not expect this invitation, you can ignore this email.",
                    "<p>Hello,</p>"
                            + "<p>You have been invited to become a <strong>HomiQ Administrator</strong>.</p>"
                            + "<p>Open the secure link below to complete your profile:</p>"
                            + "<p><a href=\"" + acceptanceUrl + "\">Accept HomiQ Admin invitation</a></p>"
                            + "<p>This invitation expires in 24 hours and can be used once.</p>"
                            + "<p>If you did not expect this invitation, you can ignore this email.</p>");
        } catch (MessagingException exception) {
            throw new IllegalStateException(
                    "Unable to prepare admin invitation email", exception);
        }
        mailSender.send(message);
    }

    public void sendInvitationOtp(String email, String otp) {
        if (fromEmail == null || fromEmail.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_USERNAME is required to send admin verification OTP");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject("Your HomiQ Admin invitation verification code");
        message.setText(
                "Your HomiQ Admin invitation verification code is "
                        + otp + ". It expires in 10 minutes.");
        mailSender.send(message);
    }
}
