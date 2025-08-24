package com.example.onlineBanking.service;

import com.example.onlineBanking.dto.LoginRequest;
import com.example.onlineBanking.exception.ResourceNotFoundException;
import com.example.onlineBanking.modal.User;
import com.example.onlineBanking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepository;

    @Override // This annotation confirms you are implementing the interface method
    public User authenticateUser(LoginRequest loginRequest) {
    	System.out.println("=== BACKEND LOGIN DEBUG ===");
    	System.out.println("Username: " + loginRequest.getUsername());
    	System.out.println("Password: " + loginRequest.getPassword());
    	System.out.println("Requested Role: " + loginRequest.getRole());
    	System.out.println("===========================");
    	
        User user = userRepository.findByUsername(loginRequest.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid username or password"));
        
        System.out.println("Found user: " + user.getUsername());
        System.out.println("User actual role: " + (user.getRole() != null ? user.getRole().getRoleName() : "null"));

        boolean isPasswordCorrect = loginRequest.getPassword().equals(user.getPassword());
        System.out.println("Password correct: " + isPasswordCorrect);

        if (!isPasswordCorrect) {
            System.out.println("=== LOGIN ERROR: Invalid password ===");
            throw new ResourceNotFoundException("Invalid username or password");
        }

        // Check if user is active
        if (!user.isActive()) {
            System.out.println("=== LOGIN ERROR: Account deactivated ===");
            throw new IllegalStateException("Account is deactivated. Please contact support to reactivate your account.");
        }

        // Check if role matches (if role is provided in request)
        if (loginRequest.getRole() != null && !loginRequest.getRole().trim().isEmpty()) {
            String userRole = user.getRole() != null ? user.getRole().getRoleName() : null;
            if (!loginRequest.getRole().equals(userRole)) {
                System.out.println("=== LOGIN ERROR: Role mismatch ===");
                System.out.println("Expected role: " + loginRequest.getRole());
                System.out.println("Actual role: " + userRole);
                throw new IllegalStateException("Login failed: Username '" + loginRequest.getUsername() + "' is not associated with the '" + loginRequest.getRole() + "' role.");
            }
        }

        System.out.println("=== LOGIN SUCCESS ===");
        System.out.println("User authenticated successfully");
        System.out.println("=====================");
        
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);
        return user;
    }
}