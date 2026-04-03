package com.posthub.iamservice.integration.controller;

import com.posthub.iamservice.model.constants.AuthenticationConstants;
import com.posthub.iamservice.model.entity.Role;
import com.posthub.iamservice.model.entity.User;
import com.posthub.iamservice.model.enums.RegistrationStatus;
import com.posthub.iamservice.repository.RoleRepository;
import com.posthub.iamservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "security.gateway.edge-only.enabled=false",
        "security.gateway.internal-header-value=test-gateway-internal-key",
        "GATEWAY_INTERNAL_HEADER_VALUE=test-gateway-internal-key"
})

@Transactional
class UserControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private User userOwner;
    private User userOther;
    private User adminUser;

    @BeforeEach
    void setUpUser() {

        Role roleUser = roleRepository.findByName("USER")
                .orElseThrow(() -> new IllegalStateException("Role USER not found in DB (Flyway migration V8 expected)"));

        Role roleAdmin = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("Role ADMIN not found in DB (Flyway migration V8 expected)"));

        userOwner = createUserWithRole(roleUser, "owner");
        userOther = createUserWithRole(roleUser, "other");
        adminUser = createUserWithRole(roleAdmin, "admin");

    }

    @Test
    @DisplayName("GET /users/private/{id}: без Authorization → 401 Unauthorized")
    void getUserById_withoutAuthorization_returns401() throws Exception {
        mockMvc.perform(

                        get("/users/private/{id}", 999)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /users/private/{id}: невалидные trusted headers → 401 Unauthorized")
    void getUserById_withInvalidTrustedHeaders_returns401() throws Exception {

        mockMvc.perform(
                        get("/users/private/{id}", 1)
                                .header(AuthenticationConstants.X_USER_ID_HEADER, "definitely-not-a-number")
                                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, "admin@mail.com")
                                .header(AuthenticationConstants.X_USER_ROLES_HEADER, "ADMIN")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /users/private/{id}: USER читает СЕБЯ → 200 OK")
    void getUserById_userReadsSelf_returns200() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", userOwner.getId()),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.id").value(userOwner.getId()))
                .andExpect(jsonPath("$.payload.username").value(userOwner.getUsername()))
                .andExpect(jsonPath("$.payload.email").value(userOwner.getEmail()));
    }

    @Test
    @DisplayName("GET /users/private/{id}: USER читает ДРУГОГО пользователя → 403 Forbidden (access denied)")
    void getUserById_userReadsOther_returns403() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", userOther.getId()),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /users/private/{id}: ADMIN читает другого пользователя → 200 OK")
    void getUserById_adminReadsOther_returns200() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", userOther.getId()),
                                adminUser
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.id").value(userOther.getId()));
    }

    @Test
    @DisplayName("GET /users/private/{id}: ADMIN читает несуществующего пользователя → 404 Not Found")
    void getUserById_adminReadsMissing_returns404() throws Exception {

        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", 999_999_999),
                                adminUser
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /users/private/{id}: id <= 0 → 400 Bad Request (валидация контроллера)")
    void getUserById_invalidId_returns400() throws Exception {

        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", 0),
                                adminUser
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /users/private/{id}: невалидное тело → 400 Bad Request (валидация DTO)")
    void updateUser_invalidBody_returns400() throws Exception {

        String invalidJson = """
                {
                  "username": ""
                }
                """;

        mockMvc.perform(
                        authorizedAs(
                                put("/users/private/{id}", userOwner.getId()),
                                userOwner
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidJson)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.username").value("Username cannot be empty"));
    }

    @Test
    @DisplayName("PUT /users/private/{id}: USER обновляет СЕБЯ → 200 OK и payload.username изменился")
    void updateUser_userUpdatesSelf_returns200() throws Exception {

        String suffix = UUID.randomUUID().toString().substring(0, 8);

        String newUsername = "updated_owner_" + suffix;
        String newEmail = "updated_owner_" + suffix + "@mail.com";
        String newPassword = "newPassword_" + suffix;

        String json = """
                {
                  "username": "%s",
                  "password": "%s",
                  "email": "%s"
                }
                """.formatted(newUsername, newPassword, newEmail);

        mockMvc.perform(
                        authorizedAs(
                                put("/users/private/{id}", userOwner.getId()),
                                userOwner
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.id").value(userOwner.getId()))
                .andExpect(jsonPath("$.payload.username").value(newUsername))
                .andExpect(jsonPath("$.payload.email").value(newEmail));
    }

    @Test
    @DisplayName("PUT /users/private/{id}: USER обновляет ДРУГОГО → 403 Forbidden")
    void updateUser_userUpdatesOther_returns403() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String json = """
                {
                  "username": "updated_other_%s",
                  "password": "newPassword_%s",
                  "email": "updated_other_%s@mail.com"
                }
                """.formatted(suffix, suffix, suffix);

        mockMvc.perform(
                        authorizedAs(
                                put("/users/private/{id}", userOther.getId()),
                                userOwner
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /users/private/{id}: ADMIN обновляет другого пользователя → 200 OK")
    void updateUser_adminUpdatesOther_returns200() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String json = """
                {
                  "username": "admin_updated_%s",
                  "password": "newPassword_%s",
                  "email": "admin_updated_%s@mail.com"
                }
                """.formatted(suffix, suffix, suffix);

        mockMvc.perform(
                        authorizedAs(
                                put("/users/private/{id}", userOther.getId()),
                                adminUser
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.id").value(userOther.getId()));
    }

    @Test
    @DisplayName("PUT /users/private/{id}: ADMIN обновляет несуществующего пользователя → 404 Not Found")
    void updateUser_adminUpdatesMissing_returns404() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String json = """
                {
                  "username": "missing_%s",
                  "password": "missing_%s",
                  "email": "missing_%s@mail.com"
                }
                """.formatted(suffix, suffix, suffix);

        mockMvc.perform(
                        authorizedAs(
                                put("/users/private/{id}", 999_999_999),
                                adminUser
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /users/private/{id}: USER удаляет СЕБЯ → 200 OK, после этого GET по id → 404")
    void softDeleteUser_userDeletesSelf_thenGetReturns404() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                delete("/users/private/{id}", userOwner.getId()),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", userOwner.getId()),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /users/private/{id}: USER удаляет ДРУГОГО → 403 Forbidden")
    void softDeleteUser_userDeletesOther_returns403() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                delete("/users/private/{id}", userOther.getId()),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /users/private/{id}: ADMIN удаляет другого пользователя → 200 OK, после этого GET по id → 404")
    void softDeleteUser_adminDeletesOther_thenGetReturns404() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                delete("/users/private/{id}", userOther.getId()),
                                adminUser
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/{id}", userOther.getId()),
                                adminUser
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /users/private/list: USER → 403 Forbidden (нужен ADMIN/SUPER_ADMIN)")
    void getAllUsers_asUser_returns403() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/list"),
                                userOwner
                        )
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /users/private/list: ADMIN → 200 OK и корректная пагинация")
    void getAllUsers_asAdmin_returns200AndPaginationPayload() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                get("/users/private/list"),
                                adminUser
                        )
                                .param("page", "0")
                                .param("limit", "10")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.pagination.page").value(1))
                .andExpect(jsonPath("$.payload.pagination.limit").value(10))
                .andExpect(jsonPath("$.payload.content").isArray())
                .andExpect(jsonPath("$.payload.content.length()").value(greaterThan(0)));
    }

    @Test
    @DisplayName("POST /users/private/search: USER → 403 Forbidden (нужен ADMIN/SUPER_ADMIN)")
    void searchUsers_asUser_returns403() throws Exception {
        mockMvc.perform(
                        authorizedAs(
                                post("/users/private/search"),
                                userOwner
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /users/private/search: ADMIN → 200 OK и фильтр по username находит пользователя")
    void searchUsers_asAdmin_byUsername_returns200AndMatches() throws Exception {

        String json = """
                {
                  "username": "%s"
                }
                """.formatted(userOwner.getUsername());

        mockMvc.perform(
                        authorizedAs(
                                post("/users/private/search"),
                                adminUser
                        )
                                .param("page", "0")
                                .param("limit", "10")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.payload.content[*].username", hasItem(userOwner.getUsername())));
    }

    private User createUserWithRole(Role role, String prefix) {

        String suffix = UUID.randomUUID().toString().substring(0, 8);

        User user = new User();
        user.setUsername("it_" + prefix + "_" + suffix);
        user.setEmail("it_" + prefix + "_" + suffix + "@mail.com");
        user.setPassword("encodedPassword");
        user.setRegistrationStatus(RegistrationStatus.ACTIVE);
        user.setDeleted(false);
        user.getRoles().add(role);

        return userRepository.save(user);
    }

    private MockHttpServletRequestBuilder authorizedAs(MockHttpServletRequestBuilder requestBuilder, User user) {
        String roles = user.getRoles().stream()
                .map(Role::getName)
                .filter(role -> role != null && !role.isBlank())
                .collect(Collectors.joining(","));

        requestBuilder
                .header(AuthenticationConstants.X_USER_ID_HEADER, String.valueOf(user.getId()))
                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, user.getEmail())
                .header(AuthenticationConstants.X_USER_USERNAME_HEADER, user.getUsername());

        if (!roles.isBlank()) {
            requestBuilder.header(AuthenticationConstants.X_USER_ROLES_HEADER, roles);
        }

        return requestBuilder;
    }
}
