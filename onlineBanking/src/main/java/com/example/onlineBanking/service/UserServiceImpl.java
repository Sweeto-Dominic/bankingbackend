package com.example.onlineBanking.service;

import com.example.onlineBanking.modal.User;
import com.example.onlineBanking.modal.Role;
import com.example.onlineBanking.repository.UserRepository;
import com.example.onlineBanking.repository.RoleRepository;
import com.example.onlineBanking.exception.ResourceNotFoundException;
import com.example.onlineBanking.service.AuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AuditService auditService;

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public User getUserById(int id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public User createUser(User user) {
        // Check for existing username
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already exists: " + user.getUsername());
        }
        
        // Check for existing email
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists: " + user.getEmail());
        }
        
        // Check for existing phone
        if (userRepository.existsByPhone(user.getPhone())) {
            throw new RuntimeException("Phone number already exists: " + user.getPhone());
        }
        
        // Validate email format (must end with @gmail.com)
        if (user.getEmail() != null && !user.getEmail().endsWith("@gmail.com")) {
            throw new RuntimeException("Email must end with @gmail.com");
        }
        
        // Validate phone format (must be exactly 10 digits)
        if (user.getPhone() != null && !user.getPhone().matches("^\\d{10}$")) {
            throw new RuntimeException("Phone number must be exactly 10 digits");
        }
        
        // Set default role if not provided
        if (user.getRole() == null) {
            Role defaultRole = roleRepository.findByRoleName("CUSTOMER")
                    .orElseThrow(() -> new RuntimeException("Default role not found"));
            user.setRole(defaultRole);
        } else {
            // Ensure the role exists in the database
            Role role = roleRepository.findByRoleName(user.getRole().getRoleName())
                    .orElseThrow(() -> new RuntimeException("Role not found: " + user.getRole().getRoleName()));
            user.setRole(role);
        }
        
        // Set default values
        user.setActive(true);
        
        // Force createdAt to be set (regardless of current value)
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        System.out.println("Force set createdAt to: " + now);
        System.out.println("User createdAt after setting: " + user.getCreatedAt());
        
        // Set customerId to null for employees (they are not customers)
        if (user.getRole() != null && "EMPLOYEE".equals(user.getRole().getRoleName())) {
            user.setCustomerId(null);
        }
        
        System.out.println("Creating user: " + user.getUsername() + ", createdAt before save: " + user.getCreatedAt());
        System.out.println("User object before save - username: " + user.getUsername() + ", role: " + (user.getRole() != null ? user.getRole().getRoleName() : "null"));
        User savedUser = userRepository.save(user);
        System.out.println("User saved: " + savedUser.getUsername() + ", createdAt after save: " + savedUser.getCreatedAt());
        System.out.println("Saved user object - username: " + savedUser.getUsername() + ", role: " + (savedUser.getRole() != null ? savedUser.getRole().getRoleName() : "null") + ", isActive: " + savedUser.isActive());
        
        // If createdAt is still null after save, force update it
        if (savedUser.getCreatedAt() == null) {
            System.out.println("CreatedAt is still null after save, forcing update...");
            userRepository.updateCreatedAt(savedUser.getUserId(), now);
            // Refresh the user object
            savedUser = userRepository.findById(savedUser.getUserId()).orElse(savedUser);
            System.out.println("After forced update - createdAt: " + savedUser.getCreatedAt());
        }
        
        // Log the user creation activity
        // For employee creation, we need to find an admin user to log the activity
        User adminUser = userRepository.findAll().stream()
                .filter(u -> "ADMIN".equals(u.getRole().getRoleName()))
                .findFirst()
                .orElse(savedUser); // Fallback to the created user if no admin found
        
        String tableName = "EMPLOYEE".equals(savedUser.getRole().getRoleName()) ? "employees" : "users";
        auditService.logActivity(adminUser, "CREATE", tableName, savedUser.getUserId());
        
        return savedUser;
    }

    @Override
    public User updateUser(User user) {
        User existingUser = getUserById(user.getUserId());
        
        // Validate email format (must end with @gmail.com) if email is being changed
        if (user.getEmail() != null && !user.getEmail().equals(existingUser.getEmail()) && !user.getEmail().endsWith("@gmail.com")) {
            throw new RuntimeException("Email must end with @gmail.com");
        }
        
        // Validate phone format (must be exactly 10 digits) if phone is being changed
        if (user.getPhone() != null && !user.getPhone().equals(existingUser.getPhone()) && !user.getPhone().matches("^\\d{10}$")) {
            throw new RuntimeException("Phone number must be exactly 10 digits");
        }
        
        // Update fields
        existingUser.setFirstName(user.getFirstName());
        existingUser.setLastName(user.getLastName());
        existingUser.setEmail(user.getEmail());
        existingUser.setPhone(user.getPhone());
        existingUser.setUsername(user.getUsername());
        existingUser.setActive(user.isActive());
        
        // Update role if provided
        if (user.getRole() != null) {
            existingUser.setRole(user.getRole());
        }
        
        User updatedUser = userRepository.save(existingUser);
        
        // Log the user update activity
        User adminUser = userRepository.findAll().stream()
                .filter(u -> "ADMIN".equals(u.getRole().getRoleName()))
                .findFirst()
                .orElse(updatedUser);
        
        String tableName = "EMPLOYEE".equals(updatedUser.getRole().getRoleName()) ? "employees" : "users";
        auditService.logActivity(adminUser, "UPDATE", tableName, updatedUser.getUserId());
        
        return updatedUser;
    }

    @Override
    public void deleteUser(int id) {
        User user = getUserById(id);
        
        // Log the user deletion activity before deleting
        User adminUser = userRepository.findAll().stream()
                .filter(u -> "ADMIN".equals(u.getRole().getRoleName()))
                .findFirst()
                .orElse(user);
        
        String tableName = "EMPLOYEE".equals(user.getRole().getRoleName()) ? "employees" : "users";
        auditService.logActivity(adminUser, "DELETE", tableName, user.getUserId());
        
        userRepository.delete(user);
    }

    @Override
    public List<User> searchUsers(String query) {
        String searchQuery = query.toLowerCase();
        return userRepository.findAll().stream()
                .filter(user -> 
                    user.getFirstName().toLowerCase().contains(searchQuery) ||
                    user.getLastName().toLowerCase().contains(searchQuery) ||
                    user.getEmail().toLowerCase().contains(searchQuery) ||
                    user.getUsername().toLowerCase().contains(searchQuery)
                )
                .collect(Collectors.toList());
    }
}
