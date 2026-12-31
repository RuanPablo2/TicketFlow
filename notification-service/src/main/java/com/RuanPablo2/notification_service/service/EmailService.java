package com.RuanPablo2.notification_service.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailService {

    private static final String SITE_URL = "https://ticketflow-web.netlify.app";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    public void sendHtmlEmail(String to, String subject, String userName, String ticketTitle, Long ticketId) {
        try {
            Context context = new Context();
            context.setVariable("userName", userName);
            context.setVariable("ticketTitle", ticketTitle);
            context.setVariable("ticketId", ticketId);
            context.setVariable("ticketLink", SITE_URL + "/tickets/" + ticketId);

            String process = templateEngine.process("ticket-email", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setSubject(subject);
            helper.setText(process, true);
            helper.setTo(to);

            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Error sending HTML email", e);
        }
    }

    public void sendPasswordResetEmail(String to, String userName, String token) {
        try {
            String resetLink = SITE_URL + "/reset-password?token=" + token;

            Context context = new Context();
            context.setVariable("userName", userName);
            context.setVariable("resetLink", resetLink);

            String process = templateEngine.process("password-reset-email", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setSubject("Crie uma nova senha no TicketFlow");
            helper.setText(process, true);
            helper.setTo(to);

            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Error sending HTML email for password reset", e);
        }
    }
}