package com.RuanPablo2.TicketFlow.controller;

import com.RuanPablo2.TicketFlow.entity.Ticket;
import com.RuanPablo2.TicketFlow.entity.User;
import com.RuanPablo2.TicketFlow.entity.enums.Role;
import com.RuanPablo2.TicketFlow.entity.enums.TicketCategory;
import com.RuanPablo2.TicketFlow.entity.enums.TicketPriority;
import com.RuanPablo2.TicketFlow.entity.enums.TicketStatus;
import com.RuanPablo2.TicketFlow.repository.TicketRepository;
import com.RuanPablo2.TicketFlow.repository.UserRepository;
import com.RuanPablo2.TicketFlow.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TicketControllerTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TokenService tokenService;

    private User client;
    private User support;

    @BeforeEach
    void setUp() {
        client = userRepository.save(new User(null, "Client", "client@example.com", "hash", Role.CLIENT));
        support = userRepository.save(new User(null, "Support", "support@example.com", "hash", Role.SUPPORT));
        for (int i = 1; i <= 12; i++) {
            saveTicket("Ticket " + i, TicketCategory.BUG, TicketPriority.LOW, TicketStatus.OPEN, null);
        }
        saveTicket("Finance", TicketCategory.FINANCE, TicketPriority.HIGH, TicketStatus.IN_PROGRESS, support);
        saveTicket("Closed", TicketCategory.FINANCE, TicketPriority.HIGH, TicketStatus.RESOLVED, support);
    }

    @ParameterizedTest
    @CsvSource({
            "'', 14",
            "?includeResolved=false, 13",
            "?category=FINANCE, 2",
            "?category=FINANCE&includeResolved=false, 1",
            "?priority=LOW, 12",
            "?category=BUG&priority=HIGH, 0"
    })
    @DisplayName("Should count every ticket that matches the filters")
    void getAllTickets_ShouldFilter(String query, int total) throws Exception {
        list("/api/tickets" + query, client)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(total));
    }

    @Test
    @DisplayName("Should reach the tickets beyond the first page")
    void getAllTickets_ShouldPaginate() throws Exception {
        list("/api/tickets?page=1&size=10&sort=id,asc", client)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(4))
                .andExpect(jsonPath("$.content[3].title").value("Closed"));
    }

    @Test
    @DisplayName("Should filter the tickets assigned to the support agent")
    void getMyAssignedTickets_ShouldFilter() throws Exception {
        list("/api/tickets/my-queue", support).andExpect(jsonPath("$.totalElements").value(2));
        list("/api/tickets/my-queue?includeResolved=false", support)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Finance"));
    }

    @Test
    @DisplayName("Should send the dates with their time zone")
    void getAllTickets_ShouldSendDatesInUtc() throws Exception {
        list("/api/tickets", client).andExpect(jsonPath("$.content[0].createdAt").value(endsWith("Z")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/tickets?sort=unknown", "/api/tickets?category=UNKNOWN", "/api/tickets/abc"})
    @DisplayName("Should answer 400 when a parameter is invalid")
    void invalidParameter_ShouldReturnBadRequest(String path) throws Exception {
        list(path, client)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("TF-1001"));
    }

    @Test
    @DisplayName("Should answer 400 when the body is invalid")
    void invalidBody_ShouldReturnBadRequest() throws Exception {
        create("{").andExpect(status().isBadRequest());
        create("{\"title\":\"A\",\"description\":\"B\",\"category\":\"UNKNOWN\"}").andExpect(status().isBadRequest());
        create("{\"title\":\"" + "x".repeat(256) + "\",\"description\":\"B\",\"category\":\"BUG\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should tell unknown routes, wrong methods and missing sessions apart")
    void errors_ShouldKeepTheirStatus() throws Exception {
        list("/api/unknown", client).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/tickets").header("Authorization", bearer(client)))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        list("/api/tickets/stats", client).andExpect(status().isForbidden());
    }

    private void saveTicket(String title, TicketCategory category, TicketPriority priority, TicketStatus status, User agent) {
        Ticket ticket = new Ticket();
        ticket.setTitle(title);
        ticket.setDescription("Description");
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(status);
        ticket.setClient(client);
        ticket.setAssignedSupport(agent);
        ticketRepository.save(ticket);
    }

    private ResultActions create(String body) throws Exception {
        return mockMvc.perform(post("/api/tickets")
                .header("Authorization", bearer(client))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions list(String path, User user) throws Exception {
        return mockMvc.perform(get(path).header("Authorization", bearer(user)));
    }

    private String bearer(User user) {
        return "Bearer " + tokenService.generateToken(user);
    }
}
