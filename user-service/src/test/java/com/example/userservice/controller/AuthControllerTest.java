package com.example.userservice.controller;

import com.example.userservice.exception.GlobalExceptionHandler;
import com.example.userservice.model.User;
import com.example.userservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static User userWithId(long id, String username) {
        User user = new User(username, "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    // signup

    @Test
    void signupCreatesUser() throws Exception {
        when(userService.signup("anna", "secret1")).thenReturn(userWithId(1L, "anna"));

        postJson("/signup", """
                {"username": "anna", "password": "secret1"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.username").value("anna"));
    }

    @Test
    void signupTrimsSurroundingSpacesFromTheUsername() throws Exception {
        when(userService.signup("anna", "secret1")).thenReturn(userWithId(1L, "anna"));

        postJson("/signup", """
                {"username": "  anna  ", "password": "secret1"}
                """)
                .andExpect(status().isCreated());

        verify(userService).signup("anna", "secret1");
    }

    @Test
    void signupRejectsTooShortUsername() throws Exception {
        postJson("/signup", """
                {"username": "ab", "password": "secret1"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username must be 3-30 characters"));

        verifyNoInteractions(userService);
    }

    @Test
    void signupRejectsTooLongUsername() throws Exception {
        String json = "{\"username\": \"" + "a".repeat(31) + "\", \"password\": \"secret1\"}";

        postJson("/signup", json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username must be 3-30 characters"));

        verifyNoInteractions(userService);
    }

    @Test
    void signupRejectsTooShortPassword() throws Exception {
        postJson("/signup", """
                {"username": "anna", "password": "12345"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Password must be at least 6 characters"));

        verifyNoInteractions(userService);
    }

    @Test
    void signupRejectsBlankUsername() throws Exception {
        postJson("/signup", """
                {"username": "   ", "password": "secret1"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Username and password are required")));

        verifyNoInteractions(userService);
    }

    @Test
    void signupRejectsMissingPassword() throws Exception {
        postJson("/signup", """
                {"username": "anna"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username and password are required"));

        verifyNoInteractions(userService);
    }

    @Test
    void validationErrorsUseTheSameJsonShapeAsOtherErrors() throws Exception {
        postJson("/signup", """
                {"username": "ab", "password": "secret1"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/signup"));
    }

    @Test
    void signupReturnsConflictWhenUsernameIsTaken() throws Exception {
        when(userService.signup("anna", "secret1"))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken"));

        postJson("/signup", """
                {"username": "anna", "password": "secret1"}
                """)
                .andExpect(status().isConflict());
    }

    @Test
    void signupRejectsMalformedJson() throws Exception {
        postJson("/signup", "{\"username\": ")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    // login

    @Test
    void loginReturnsTheUserId() throws Exception {
        when(userService.login("anna", "secret1")).thenReturn(userWithId(7L, "anna"));

        postJson("/login", """
                {"username": "anna", "password": "secret1"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.username").value("anna"));
    }

    @Test
    void loginRejectsBlankPassword() throws Exception {
        postJson("/login", """
                {"username": "anna", "password": ""}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username and password are required"));

        verifyNoInteractions(userService);
    }

    @Test
    void loginAppliesNoLengthRulesSoAShortWrongPasswordIsA401() throws Exception {
        when(userService.login("anna", "x"))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        postJson("/login", """
                {"username": "anna", "password": "x"}
                """)
                .andExpect(status().isUnauthorized());
    }

    // logout

    @Test
    void logoutReturnsOk() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().isOk());

        verifyNoInteractions(userService);
    }
}
