package com.web.facilityflow.controller;

import com.web.facilityflow.model.User;
import com.web.facilityflow.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

 @Autowired
 private UserService userService;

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

}
