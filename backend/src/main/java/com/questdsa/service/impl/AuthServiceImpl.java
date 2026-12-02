package com.questdsa.service.impl;

import com.questdsa.dto.*;
import com.questdsa.entity.Role;
import com.questdsa.entity.User;
import com.questdsa.entity.UserSettings;
import com.questdsa.exception.EmailAlreadyExistsException;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.exception.TokenRefreshException;
import com.questdsa.exception.TokenReuseException;
import com.questdsa.exception.UsernameAlreadyExistsException;
import com.questdsa.repository.RoleRepository;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import com.questdsa.security.AuthCookieManager;
import com.questdsa.security.JwtTokenProvider;
import com.questdsa.service.AuthService;
import com.questdsa.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuthCookieManager authCookieManager;
    private final AuthenticationManager authenticationManager;
    private final com.questdsa.security.GoogleTokenVerifier googleTokenVerifier;

    public AuthServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserSettingsRepository userSettingsRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            AuthCookieManager authCookieManager,
            AuthenticationManager authenticationManager,
            com.questdsa.security.GoogleTokenVerifier googleTokenVerifier) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.authCookieManager = authCookieManager;
        this.authenticationManager = authenticationManager;
        this.googleTokenVerifier = googleTokenVerifier;
    }

    @Override
    public UserResponse register(RegisterRequest request) {
        String trimmedUsername = request.getUsername().trim();
        String trimmedEmail = request.getEmail().trim().toLowerCase();

        // 1. Uniqueness check
        if (userRepository.existsByUsername(trimmedUsername)) {
            throw new UsernameAlreadyExistsException("Username '" + trimmedUsername + "' is already taken");
        }
        if (userRepository.existsByEmail(trimmedEmail)) {
            throw new EmailAlreadyExistsException("Email '" + trimmedEmail + "' is already registered");
        }

        // 2. Fetch default role ROLE_USER
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER", "Standard DSA Challenger")));

        // 3. Create User entity with BCrypt password hash (work factor 12)
        User user = new User();
        user.setUsername(trimmedUsername);
        user.setEmail(trimmedEmail);
        user.setFullName(request.getName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRoles(Collections.singleton(userRole));
        user.setEnabled(true);
        user.setAvatar("warrior");
        user.setOnboardingComplete(false);

        User savedUser = userRepository.save(user);

        // 4. Create and persist associated UserSettings
        UserSettings settings = new UserSettings(savedUser);
        settings.setDailyGoal(6);
        settings.setSoundEffects(true);
        settings.setReducedMotion(false);
        settings.setNotifications(true);
        settings.setTimezone("UTC");
        userSettingsRepository.save(settings);

        savedUser.setSettings(settings);

        log.info("Registered new user '{}' (ID: {})", savedUser.getUsername(), savedUser.getId());
        return mapToUserResponse(savedUser);
    }

    @Override
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String identifier = request.getUsernameOrEmail().trim();

        // Find user by username or email
        User user = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier.toLowerCase()))
                .orElseThrow(() -> new BadCredentialsException("Invalid username/email or password"));

        if (user.getPasswordHash() == null) {
            throw new BadCredentialsException("This account was created with Google Sign-In. Please sign in with Google or reset your password.");
        }

        // Authenticate with AuthenticationManager
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getUsername(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        log.info("User '{}' successfully logged in", user.getUsername());
        return generateAuthResponse(user, response);
    }

    @Override
    public AuthResponse loginWithGoogle(GoogleAuthRequest request, HttpServletResponse response) {
        com.questdsa.security.GoogleUserInfo googleInfo = googleTokenVerifier.verifyToken(request.getIdToken());
        String sub = googleInfo.sub();
        String email = googleInfo.email().trim().toLowerCase();

        // Case 1: Google ID is already linked to an existing user
        java.util.Optional<User> existingGoogleUser = userRepository.findByGoogleId(sub);
        if (existingGoogleUser.isPresent()) {
            User user = existingGoogleUser.get();
            log.info("Google login successful for user '{}' (ID: {})", user.getUsername(), user.getId());
            return generateAuthResponse(user, response);
        }

        // Case 2: Email is already registered without this Google ID
        java.util.Optional<User> existingEmailUser = userRepository.findByEmail(email);
        if (existingEmailUser.isPresent()) {
            User user = existingEmailUser.get();
            if (user.getGoogleId() != null && !user.getGoogleId().equals(sub)) {
                throw new BadCredentialsException("This account is already linked to a different Google identity.");
            }

            // Never automatically link accounts without authentication proof
            String linkPassword = request.getLinkPassword();
            if (linkPassword == null || linkPassword.isBlank()) {
                throw new com.questdsa.exception.AccountLinkingRequiredException(
                        email,
                        "An account with email '" + email + "' already exists. Please enter your account password to link your Google identity."
                );
            }

            // Verify account password before linking
            if (user.getPasswordHash() == null || !passwordEncoder.matches(linkPassword, user.getPasswordHash())) {
                throw new BadCredentialsException("Invalid password for linking Google account");
            }

            // Securely link Google identity
            user.setGoogleId(sub);
            userRepository.save(user);
            log.info("Linked Google identity to existing account '{}' (ID: {})", user.getUsername(), user.getId());
            return generateAuthResponse(user, response);
        }

        // Case 3: Completely new user registering with Google
        String baseUsername = generateBaseUsername(email, googleInfo.name());
        String uniqueUsername = generateUniqueUsername(baseUsername);

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER", "Standard DSA Challenger")));

        User newUser = new User();
        newUser.setUsername(uniqueUsername);
        newUser.setEmail(email);
        String displayName = (googleInfo.name() != null && !googleInfo.name().isBlank()) ? googleInfo.name().trim() : uniqueUsername;
        newUser.setFullName(displayName.length() > 100 ? displayName.substring(0, 100) : displayName);
        newUser.setGoogleId(sub);
        newUser.setPasswordHash(null);
        newUser.setRoles(Collections.singleton(userRole));
        newUser.setEnabled(true);
        newUser.setAvatar("warrior");
        newUser.setOnboardingComplete(false);

        User savedUser = userRepository.save(newUser);

        UserSettings settings = new UserSettings(savedUser);
        settings.setDailyGoal(6);
        settings.setSoundEffects(true);
        settings.setReducedMotion(false);
        settings.setNotifications(true);
        settings.setTimezone("UTC");
        userSettingsRepository.save(settings);

        savedUser.setSettings(settings);
        log.info("Registered new user via Google '{}' (ID: {})", savedUser.getUsername(), savedUser.getId());
        return generateAuthResponse(savedUser, response);
    }

    private AuthResponse generateAuthResponse(User user, HttpServletResponse response) {
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), roleNames);
        String rawRefreshToken = refreshTokenService.createRefreshToken(user);
        authCookieManager.attachRefreshTokenCookie(response, rawRefreshToken);
        return new AuthResponse(accessToken, jwtTokenProvider.getAccessTokenExpirationMs(), mapToUserResponse(user));
    }

    private String generateBaseUsername(String email, String name) {
        String candidate = "";
        if (name != null && !name.isBlank()) {
            candidate = name.toLowerCase().replaceAll("[^a-z0-9_]", "");
        }
        if (candidate.length() < 3 && email != null) {
            String prefix = email.split("@")[0].toLowerCase().replaceAll("[^a-z0-9_]", "");
            candidate = prefix;
        }
        if (candidate.length() < 3) {
            candidate = "coder_" + (System.currentTimeMillis() % 10000);
        }
        if (candidate.length() > 40) {
            candidate = candidate.substring(0, 40);
        }
        return candidate;
    }

    private String generateUniqueUsername(String base) {
        if (!userRepository.existsByUsername(base)) {
            return base;
        }
        int counter = 1;
        while (userRepository.existsByUsername(base + counter)) {
            counter++;
        }
        return base + counter;
    }

    @Override
    @Transactional(noRollbackFor = {TokenReuseException.class, TokenRefreshException.class})
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefreshToken = authCookieManager.extractRefreshTokenFromCookies(request)
                .orElseThrow(() -> new TokenRefreshException("Refresh token cookie is missing"));

        // Rotate token with reuse detection
        RefreshTokenService.RotationResult result = refreshTokenService.rotateRefreshToken(rawRefreshToken);
        User user = result.user();

        // Generate new JWT access token
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());
        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), roleNames);

        // Attach replacement refresh token cookie
        authCookieManager.attachRefreshTokenCookie(response, result.newRawRefreshToken());

        log.debug("Refreshed access token for user '{}'", user.getUsername());
        return new AuthResponse(newAccessToken, jwtTokenProvider.getAccessTokenExpirationMs(), mapToUserResponse(user));
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        authCookieManager.extractRefreshTokenFromCookies(request)
                .ifPresent(refreshTokenService::revokeToken);

        authCookieManager.clearRefreshTokenCookie(response);
        SecurityContextHolder.clearContext();
        log.info("User logged out successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return mapToUserResponse(user);
    }

    public static UserResponse mapToUserResponse(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        UserSettingsDto settingsDto = null;
        UserSettings settings = user.getSettings();
        if (settings != null) {
            settingsDto = new UserSettingsDto(
                    settings.getTheme() != null ? settings.getTheme().name() : "light",
                    settings.isSoundEffects(),
                    settings.isReducedMotion(),
                    settings.isNotifications(),
                    settings.getTimezone(),
                    settings.getChallengeStartDate(),
                    settings.getDailyGoal()
            );
        }

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatar(),
                user.isOnboardingComplete(),
                roles,
                settingsDto,
                user.getCreatedAt()
        );
    }
}
