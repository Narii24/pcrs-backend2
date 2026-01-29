package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs.UserDTO;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:3000")
public class UserController {

    @Autowired
    private UserService userService;

    // --- GET ALL USERS ---
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        List<UserDTO> users = userService.listAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    // --- GET USER BY ID ---
    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable String id) {
        User user = userService.getById(id);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(convertToDTO(user));
    }

    // --- POST (CREATE / REGISTER) ---
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> createUser(@RequestBody Map<String, Object> payload) {
        String username = readString(payload, "username", "userName");
        String firstName = readString(payload, "firstName", "given_name", "name");
        String lastName = readString(payload, "lastName", "family_name", "surname");
        String role = readString(payload, "role", "userRole");

        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is required");
        }

        if (firstName == null || firstName.isBlank()) {
            firstName = username;
        }
        if (lastName == null || lastName.isBlank()) {
            lastName = "User";
        }
        if (role == null || role.isBlank()) {
            role = "USER";
        }

        if (userService.getByUsername(username.trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        User user = new User();
        user.setUserId(UUID.randomUUID().toString());
        user.setUsername(username.trim());
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setRole(role.trim());
        user.setPassword("EXTERNAL_AUTH");
        user.setIsActive(true);

        try {
            User savedUser = userService.save(user);
            return new ResponseEntity<>(convertToDTO(savedUser), HttpStatus.CREATED);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "User save failed: " + ex.getClass().getSimpleName() + ": " + ex.getMessage()
            );
        }
    }

    // --- PUT (UPDATE) ---
    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> updateUser(@PathVariable String id, @RequestBody UserDTO userDTO) {
        User existingUser = userService.getById(id);
        if (existingUser == null) {
            return ResponseEntity.notFound().build();
        }

        // Update profile fields
        existingUser.setFirstName(userDTO.getFirstName());
        existingUser.setLastName(userDTO.getLastName());
        existingUser.setRole(userDTO.getRole());
        existingUser.setIsActive(userDTO.getIsActive());

        // Note: We typically don't update 'username' or 'createdAt' via this DTO
        // to maintain audit integrity.

        User updatedUser = userService.save(existingUser);
        return ResponseEntity.ok(convertToDTO(updatedUser));
    }

    // --- DELETE ---
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable String id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // --- MAPPERS ---

    private UserDTO convertToDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setUserId(user.getUserId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setUsername(user.getUsername());
        dto.setRole(user.getRole());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setIsActive(user.getIsActive());
        return dto;
    }

    private User convertToEntity(UserDTO dto) {
        User user = new User();

        String rawId = dto.getUserId();
        String userId = (rawId != null && !rawId.trim().isEmpty()) ? rawId.trim() : UUID.randomUUID().toString();
        user.setUserId(userId);

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setUsername(dto.getUsername());

        String role = dto.getRole() != null ? dto.getRole() : "USER";
        user.setRole(role);

        if (dto.getCreatedAt() != null) {
            user.setCreatedAt(dto.getCreatedAt());
        }

        Boolean active = dto.getIsActive() != null ? dto.getIsActive() : Boolean.TRUE;
        user.setIsActive(active);

        user.setPassword("EXTERNAL_AUTH");

        return user;
    }

    private String readString(Map<String, Object> payload, String... keys) {
        if (payload == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            Object value = payload.get(key);
            if (value != null) {
                String s = value.toString();
                if (!s.isBlank()) {
                    return s;
                }
            }
        }
        return null;
    }
}
