package com.web.facilityflow.controller;

import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.UserRepo;
import com.web.facilityflow.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

 @Autowired
 private UserService userService;
 @Autowired
 private UserRepo  userRepo;

 @PostMapping("/register")
 public User add(@RequestBody User user) {
     return ResponseEntity.ok(userService.add(user)).getBody();
 }

    @PostMapping("/login")
    public String login(@RequestBody User user) {
        return ResponseEntity.ok(userService.verify(user)).getBody();
    }

    @GetMapping("/greet")
    @PreAuthorize("hasRole('ROLE_USER')")
    public String greet() {
     return "Hello USER";
    }

    @GetMapping("/me")
    public ResponseEntity<User> getCurrentUser() {
        return ResponseEntity.ok(userService.getCurrentUser());
    }

    @GetMapping("/directory")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public List<Map<String, String>> directory() {
        return userRepo.findAll().stream()
                .map(u -> Map.of(
                        "id", String.valueOf(u.getId()),
                        "name", Objects.toString(u.getName(), "Unnamed user"),
                        "roles", String.valueOf(u.getRoles())))
                .toList();
    }

}
