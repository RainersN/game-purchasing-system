package com.example.userservice.service;

import com.example.userservice.model.User;
import com.example.userservice.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Registers a new user. The input is already validated by the request record. 409 if the username is taken. */
    public User signup(String username, String password) {
        if (userRepository.existsByUsername(username)) {
            throw usernameTaken();
        }
        try {
            return userRepository.save(new User(username, passwordEncoder.encode(password)));
        } catch (DataIntegrityViolationException e) {
            // two signups with the same name at the same moment: the unique constraint caught the second one
            throw usernameTaken();
        }
    }

    /** Checks the credentials. 401 with the same message whether the username or the password is wrong. */
    public User login(String username, String password) {
        return userRepository.findByUsername(username)
                .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
    }

    private ResponseStatusException usernameTaken() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
    }
}
