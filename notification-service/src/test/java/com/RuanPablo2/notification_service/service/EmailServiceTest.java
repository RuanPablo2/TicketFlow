package com.RuanPablo2.notification_service.service;

import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmailServiceTest {

    private final MimeMessage message = new MimeMessage((Session) null);
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(message);
        emailService = new EmailService(mailSender, templateEngine);
    }

    @Test
    @DisplayName("Should confirm the ticket instead of offering a password reset")
    void sendHtmlEmail_ShouldDescribeTheTicket() throws Exception {
        emailService.sendHtmlEmail("ana@example.com", "Recebemos seu chamado nº 7", "Ana", "Printer offline", 7L);

        String html = html(message);
        assertEquals("ana@example.com", message.getAllRecipients()[0].toString());
        assertTrue(html.contains("Ana"));
        assertTrue(html.contains("Printer offline"));
        assertTrue(html.contains("href=\"https://ticketflow-web.netlify.app/tickets/7\""));
        assertFalse(html.contains("senha"));
    }

    @Test
    @DisplayName("Should send the link that creates a new password")
    void sendPasswordResetEmail_ShouldOfferTheLink() throws Exception {
        emailService.sendPasswordResetEmail("ana@example.com", "Ana", "abc.def");

        String html = html(message);
        String link = "https://ticketflow-web.netlify.app/reset-password?token=abc.def";
        assertEquals("ana@example.com", message.getAllRecipients()[0].toString());
        assertTrue(html.contains("href=\"" + link + "\""));
        assertTrue(html.contains(">" + link + "<"));
        assertTrue(html.contains("15 minutos"));
    }

    private String html(Part part) throws Exception {
        if (part.getContent() instanceof Multipart multipart) {
            StringBuilder content = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                content.append(html(multipart.getBodyPart(i)));
            }
            return content.toString();
        }
        return part.getContent().toString();
    }
}
