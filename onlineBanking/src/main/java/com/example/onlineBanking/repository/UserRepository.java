package com.example.onlineBanking.repository;


import com.example.onlineBanking.modal.User;
import com.example.onlineBanking.modal.Role;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    // Checks if a user exists with the given username
    boolean existsByUsername(String username);
    
    // Checks if a user exists with the given email
    boolean existsByEmail(String email);

    // Checks if a user exists with the given phone number
    boolean existsByPhone(String phone);
    
 // Add this method to find a user by their username for login
    Optional<User> findByUsername(String username);
    
    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);
    
    // Employee management methods
    List<User> findByRole(Role role);
    
    List<User> findByRoleAndFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrUsernameContainingIgnoreCase(
        Role role, String firstName, String lastName, String email, String username);
    
    // Custom method to save user with explicit createdAt setting
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE User u SET u.createdAt = :createdAt WHERE u.userId = :userId")
    void updateCreatedAt(int userId, java.time.LocalDateTime createdAt);
    
    // Custom method to update customerId without affecting other fields
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE User u SET u.customerId = :customerId WHERE u.userId = :userId")
    void updateCustomerId(int userId, Integer customerId);
}
