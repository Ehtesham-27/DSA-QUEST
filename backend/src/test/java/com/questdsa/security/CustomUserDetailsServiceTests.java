package com.questdsa.security;

import com.questdsa.entity.User;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTests {
    private final UserRepository users = mock(UserRepository.class);
    private final CustomUserDetailsService service = new CustomUserDetailsService(users);

    @Test
    void authenticatedPrincipalNeedsNoDatabaseLookup() {
        User user = new User();
        user.setId(42L);
        CustomUserDetails principal = new CustomUserDetails(user);

        assertEquals(42L, service.resolveUserId(principal));
        assertEquals(42L, service.resolveUserIdByUsernameOrEmail(principal));
        verifyNoInteractions(users);
    }

    @Test
    void ordinaryPrincipalUsesUsername() {
        UserDetails principal = new org.springframework.security.core.userdetails.User("alice", "unused", java.util.List.of());
        User user = new User();
        user.setId(13L);
        when(users.findByUsername("alice")).thenReturn(Optional.of(user));

        assertEquals(13L, service.resolveUserId(principal));
    }

    @Test
    void emailFallbackIsRestrictedToExplicitCallers() {
        String email = "alice@example.org";
        UserDetails principal = new org.springframework.security.core.userdetails.User(email, "unused", java.util.List.of());
        User user = new User();
        user.setId(23L);
        when(users.findByUsernameOrEmail(email, email)).thenReturn(Optional.of(user));

        assertThrows(ResourceNotFoundException.class, () -> service.resolveUserId(principal));
        assertEquals(23L, service.resolveUserIdByUsernameOrEmail(principal));
    }
}
