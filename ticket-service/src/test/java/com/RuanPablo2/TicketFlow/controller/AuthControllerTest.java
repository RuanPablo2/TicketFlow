package com.RuanPablo2.TicketFlow.controller;

import com.RuanPablo2.TicketFlow.config.RabbitMQConfig;
import com.RuanPablo2.TicketFlow.entity.User;
import com.RuanPablo2.TicketFlow.entity.enums.Role;
import com.RuanPablo2.TicketFlow.events.PasswordResetRequestedEvent;
import com.RuanPablo2.TicketFlow.repository.UserRepository;
import com.RuanPablo2.TicketFlow.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    private static final String EMAIL = "reset@example.com";

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        userRepository.save(new User(null, "Client", EMAIL, passwordEncoder.encode("old-password"), Role.CLIENT));
    }

    @Test
    @DisplayName("Should use the password reset link only once and never as a login")
    void passwordReset_ShouldWorkOnceAndNotLogIn() throws Exception {
        send("/api/auth/forgot-password", "{\"email\":\"" + EMAIL + "\"}").andExpect(status().isOk());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.TICKET_EXCHANGE), eq(RabbitMQConfig.PASSWORD_RESET_ROUTING_KEY), event.capture());
        String token = ((PasswordResetRequestedEvent) event.getValue()).token();

        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        resetPassword(token, "new-password").andExpect(status().isOk());
        resetPassword(token, "other-password").andExpect(status().isBadRequest());

        login("new-password").andExpect(status().isOk());
        login("other-password").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should keep accepting a login token")
    void loginToken_ShouldOpenTickets() throws Exception {
        String token = tokenService.generateToken(userRepository.findByEmail(EMAIL).orElseThrow());

        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\" \",\"email\":\"new@example.com\",\"password\":\"123456\"}",
            "{\"name\":\"New\",\"email\":\"not-an-email\",\"password\":\"123456\"}",
            "{\"name\":\"New\",\"email\":\"new@example.com\",\"password\":\"12345\"}",
            "{\"name\":\"New\",\"email\":\"new@example.com\"}"
    })
    @DisplayName("Should reject an invalid registration")
    void register_ShouldReturnBadRequest_WhenInvalid(String body) throws Exception {
        long users = userRepository.count();

        send("/api/auth/register", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("TF-1001"));

        assertEquals(users, userRepository.count());
    }

    @Test
    @DisplayName("Should create a client when the registration is valid")
    void register_ShouldCreateClient_WhenValid() throws Exception {
        send("/api/auth/register", "{\"name\":\"New\",\"email\":\"new@example.com\",\"password\":\"123456\"}")
                .andExpect(status().isCreated());

        assertEquals(Role.CLIENT, userRepository.findByEmail("new@example.com").orElseThrow().getRole());
    }

    @Test
    @DisplayName("Should explain that the email is already in use")
    void register_ShouldReturnConflict_WhenEmailExists() throws Exception {
        send("/api/auth/register", "{\"name\":\"New\",\"email\":\"" + EMAIL + "\",\"password\":\"123456\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already in use"));
    }

    @Test
    @DisplayName("Should require a role to register staff")
    void registerStaff_ShouldReturnBadRequest_WhenRoleIsMissing() throws Exception {
        User admin = userRepository.save(
                new User(null, "Admin", "admin@example.com", passwordEncoder.encode("123456"), Role.ADMIN));

        mockMvc.perform(post("/api/auth/admin/register-staff")
                        .header("Authorization", "Bearer " + tokenService.generateToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"email\":\"staff@example.com\",\"password\":\"123456\"}"))
                .andExpect(status().isBadRequest());

        assertTrue(userRepository.findByEmail("staff@example.com").isEmpty());
    }

    private ResultActions resetPassword(String token, String password) throws Exception {
        return send("/api/auth/reset-password",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}");
    }

    private ResultActions login(String password) throws Exception {
        return send("/api/auth/login", "{\"email\":\"" + EMAIL + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
