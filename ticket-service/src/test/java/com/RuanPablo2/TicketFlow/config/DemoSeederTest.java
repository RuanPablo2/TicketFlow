package com.RuanPablo2.TicketFlow.config;

import com.RuanPablo2.TicketFlow.entity.User;
import com.RuanPablo2.TicketFlow.entity.enums.Role;
import com.RuanPablo2.TicketFlow.repository.MessageRepository;
import com.RuanPablo2.TicketFlow.repository.TicketRepository;
import com.RuanPablo2.TicketFlow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@ActiveProfiles("test")
@Transactional
class DemoSeederTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private DemoSeeder demoSeeder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private MessageRepository messageRepository;

    @BeforeEach
    void setUp() {
        messageRepository.deleteAllInBatch();
        ticketRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("Should create the demo accounts even when the default admin already exists")
    void seed_ShouldCreateDemoAccounts_WhenAdminExists() {
        userRepository.save(new User(null, "Admin Master", "admin@ticketflow.com", "hash", Role.ADMIN));

        demoSeeder.seed();
        demoSeeder.seed();

        assertTrue(userRepository.findByEmail("client-test@ticketflow.com").isPresent());
        assertTrue(userRepository.findByEmail("support-test@ticketflow.com").isPresent());
        assertEquals(3, userRepository.count());
        assertEquals(4, ticketRepository.count());
    }
}
