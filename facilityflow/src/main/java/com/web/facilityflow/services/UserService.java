package com.web.facilityflow.services;

import com.web.facilityflow.exceptions.ResourceNotFoundException;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepo userrepo;
    @Autowired
    AuthenticationManager authenticationManager;
    @Autowired
    private JWTService jwtService;


    private BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder(12);

    public User add(User user) {
        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
        User saved = userrepo.save(user);
        return saved;
    }

    public String verify(User user) {
        Authentication authentication = authenticationManager
                .authenticate(new UsernamePasswordAuthenticationToken(user.getEmail(),
                        user.getPassword()));
        if (authentication.isAuthenticated()) {
            return jwtService.generatetoken(user.getEmail());
        }
        return "fail";
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        Object principal = auth.getPrincipal();

        // Case 1: principal is already a User (JWT filter path)
        if (principal instanceof User user) {
            return user;
        }

        // Case 2: principal is a UserDetails — look up by email
        if (principal instanceof org.springframework.security.core.userdetails.UserDetails) {
            return userrepo.findByEmail(auth.getName())
                    .orElseThrow(() -> new RuntimeException("User not found: " + auth.getName()));
        }

        // Case 3: principal is just a String (test path / mock auth)
        if (principal instanceof String) {
            return userrepo.findByEmail((String) principal)
                    .orElseThrow(() -> new RuntimeException("User not found: " + principal));
        }

        throw new RuntimeException("Unsupported principal type: " + principal.getClass());
    }

    public User getUserById(String userId) {
        return userrepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
    }
}
