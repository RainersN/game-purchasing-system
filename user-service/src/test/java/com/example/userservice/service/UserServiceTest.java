package com.example.userservice.service;

import com.example.userservice.model.User;
import com.example.userservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void signupSavesUserWithHashedPassword() {
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.signup("anna", "secret1");

        assertEquals("anna", saved.getUsername());
        assertNotEquals("secret1", saved.getPasswordHash());
        assertTrue(encoder.matches("secret1", saved.getPasswordHash()));
    }

    @Test
    void signupRejectsTakenUsernameWithConflict() {
        when(userRepository.existsByUsername("anna")).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> userService.signup("anna", "secret1"));

        assertEquals(409, e.getStatusCode().value());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void signupReturnsConflictWhenUniqueConstraintCatchesARace() {
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> userService.signup("anna", "secret1"));

        assertEquals(409, e.getStatusCode().value());
    }

    @Test
    void loginReturnsUserWhenPasswordMatches() {
        User user = new User("anna", encoder.encode("secret1"));
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));

        assertSame(user, userService.login("anna", "secret1"));
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User("anna", encoder.encode("secret1"));
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> userService.login("anna", "wrong-password"));

        assertEquals(401, e.getStatusCode().value());
    }

    @Test
    void loginRejectsUnknownUserWithTheSameMessageAsAWrongPassword() {
        User user = new User("anna", encoder.encode("secret1"));
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        ResponseStatusException wrongPassword = assertThrows(ResponseStatusException.class,
                () -> userService.login("anna", "wrong-password"));
        ResponseStatusException unknownUser = assertThrows(ResponseStatusException.class,
                () -> userService.login("nobody", "secret1"));

        assertEquals(401, unknownUser.getStatusCode().value());
        assertEquals(wrongPassword.getReason(), unknownUser.getReason());
    }
}
