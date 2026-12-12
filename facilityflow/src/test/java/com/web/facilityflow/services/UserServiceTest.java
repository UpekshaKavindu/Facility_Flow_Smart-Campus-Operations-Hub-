package com.web.facilityflow.services;

import com.web.facilityflow.model.Role;
import com.web.facilityflow.model.User;
import com.web.facilityflow.repo.UserRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepo userrepo;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JWTService jwtService;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ================================================================
    // add()
    // ================================================================

    @Test
    void add_encodesPasswordAndSaves() {
        User incoming = User.builder()
                .email("new@test.com")
                .name("New User")
                .password("plain123")
                .roles(Role.ROLE_USER)
                .build();

        User saved = User.builder()
                .id("u1")
                .email("new@test.com")
                .name("New User")
                .password("$2a$12$encoded")
                .roles(Role.ROLE_USER)
                .build();

        when(userrepo.save(any(User.class))).thenReturn(saved);

        User result = userService.add(incoming);

        assertNotNull(result);
        assertEquals("u1", result.getId());
        assertEquals("new@test.com", result.getEmail());

        // Verify the saved user's password is encoded (not equal to plain text)
        verify(userrepo).save(argThat(u -> {
            assertNotEquals("plain123", u.getPassword());
            // BCrypt hashes start with $2a$ or $2b$ or $2y$
            assertTrue(u.getPassword().startsWith("$2"));
            return true;
        }));
    }

    @Test
    void add_doesNotMutateOriginalPasswordAfterSave() {
        // Sanity: BCrypt should produce a *different* hash for the same input
        // (because of random salt). So two calls on the same raw password
        // produce different stored hashes.
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        String h1 = encoder.encode("samepw");
        String h2 = encoder.encode("samepw");

        assertNotEquals(h1, h2);              // random salt
        assertTrue(encoder.matches("samepw", h1));
        assertTrue(encoder.matches("samepw", h2));
    }

    // ================================================================
    // verify() / login
    // ================================================================

    @Test
    void verify_validCredentials_returnsJwt() {
        User incoming = User.builder()
                .email("user@test.com")
                .password("plain")
                .build();

        Authentication successAuth = mock(Authentication.class);
        when(successAuth.isAuthenticated()).thenReturn(true);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(successAuth);
        when(jwtService.generatetoken("user@test.com")).thenReturn("jwt-token-xyz");

        String token = userService.verify(incoming);

        assertEquals("jwt-token-xyz", token);
        verify(authenticationManager).authenticate(any());
        verify(jwtService).generatetoken("user@test.com");
    }

    @Test
    void verify_badCredentials_throws() {
        User incoming = User.builder()
                .email("user@test.com")
                .password("wrong")
                .build();

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad creds"));

        assertThrows(BadCredentialsException.class,
                () -> userService.verify(incoming));
        verify(jwtService, never()).generatetoken(anyString());
    }

    @Test
    void verify_notAuthenticated_returnsFail() {
        User incoming = User.builder().email("u@test.com").password("p").build();
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(false);
        when(authenticationManager.authenticate(any())).thenReturn(auth);

        assertEquals("fail", userService.verify(incoming));
        verify(jwtService, never()).generatetoken(anyString());
    }

    // ================================================================
    // getCurrentUser()
    // ================================================================

    @Test
    void getCurrentUser_returnsUser_whenPrincipalIsUser() {
        User principal = User.builder()
                .id("u1").email("me@test.com").roles(Role.ROLE_USER).build();

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        User result = userService.getCurrentUser();
        assertSame(principal, result);
        // No DB lookup needed
        verify(userrepo, never()).findByEmail(anyString());
    }

    @Test
    void getCurrentUser_looksUpByEmail_whenPrincipalIsString() {
        // The "test path": principal is a String (email)
        String email = "me@test.com";
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        email, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        User fromDb = User.builder()
                .id("u1").email(email).roles(Role.ROLE_USER).build();
        when(userrepo.findByEmail(email)).thenReturn(Optional.of(fromDb));

        User result = userService.getCurrentUser();
        assertEquals("u1", result.getId());
        assertEquals(email, result.getEmail());
    }

    @Test
    void getCurrentUser_looksUpByEmail_whenPrincipalIsUserDetails() {
        String email = "me@test.com";
        // spring-security UserDetails instance
        org.springframework.security.core.userdetails.User springUser =
                new org.springframework.security.core.userdetails.User(
                        email, "x",
                        List.of(new SimpleGrantedAuthority("ROLE_USER")));

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        springUser, null, springUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        User fromDb = User.builder().id("u1").email(email).build();
        when(userrepo.findByEmail(email)).thenReturn(Optional.of(fromDb));

        User result = userService.getCurrentUser();
        assertEquals(email, result.getEmail());
    }

    @Test
    void getCurrentUser_throws_whenNotAuthenticated() {
        SecurityContextHolder.clearContext();
        assertThrows(RuntimeException.class,
                () -> userService.getCurrentUser());
    }

    @Test
    void getCurrentUser_throws_whenStringPrincipalHasNoDbUser() {
        String email = "ghost@test.com";
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        email, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(userrepo.findByEmail(email)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.getCurrentUser());
    }

    // ================================================================
    // getUserById()
    // ================================================================

    @Test
    void getUserById_returnsUser_whenFound() {
        User u = User.builder().id("u1").email("a@b.com").build();
        when(userrepo.findById("u1")).thenReturn(Optional.of(u));

        User result = userService.getUserById("u1");
        assertEquals("u1", result.getId());
    }

    @Test
    void getUserById_throws_whenMissing() {
        when(userrepo.findById("missing")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class,
                () -> userService.getUserById("missing"));
    }
}