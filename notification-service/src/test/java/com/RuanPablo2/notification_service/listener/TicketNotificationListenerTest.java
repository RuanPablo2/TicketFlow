package com.RuanPablo2.notification_service.listener;

import com.RuanPablo2.notification_service.events.PasswordResetRequestedEvent;
import com.RuanPablo2.notification_service.events.TicketCreatedEvent;
import com.RuanPablo2.notification_service.service.EmailService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TicketNotificationListenerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private TicketNotificationListener listener;

    @Test
    @DisplayName("Should send the ticket confirmation to the client who opened it")
    void listenTicketCreation_ShouldSendToTheClient() {
        listener.listenTicketCreation(new TicketCreatedEvent(7L, "Printer offline", "Ana", "ana@example.com"));

        verify(emailService).sendHtmlEmail("ana@example.com", "Recebemos seu chamado nº 7", "Ana", "Printer offline", 7L);
    }

    @Test
    @DisplayName("Should not send emails to the demo accounts")
    void listeners_ShouldIgnoreDemoAccounts() {
        listener.listenTicketCreation(new TicketCreatedEvent(7L, "Printer offline", "Demo", "client-test@ticketflow.com"));
        listener.listenPasswordReset(new PasswordResetRequestedEvent("Admin@TicketFlow.com", "Demo", "token"));

        verifyNoInteractions(emailService);
    }
}
