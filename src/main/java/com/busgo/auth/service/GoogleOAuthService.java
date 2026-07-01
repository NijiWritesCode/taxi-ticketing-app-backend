package com.busgo.auth.service;

import com.busgo.auth.domain.AuthProvider;
import com.busgo.auth.domain.Role;
import com.busgo.auth.domain.User;
import com.busgo.auth.domain.UserStatus;
import com.busgo.auth.repository.UserRepository;
import com.busgo.auth.repository.RoleRepository;
import com.busgo.wallet.service.WalletService;
import com.busgo.common.audit.AuditService;
import com.busgo.common.exception.InvalidGoogleTokenException;
import com.busgo.config.BusGoProperties;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleOAuthService {

    private final BusGoProperties props;
    private final UserRepository   userRepo;
    private final RoleRepository   roleRepo;
    private final WalletService    walletSvc;
    private final AuditService     audit;

    private static final String GOOGLE_CERT_URL =
        "https://www.googleapis.com/oauth2/v3/certs";

    /**
     * Verifies the Google ID token sent from the mobile client.
     * NEVER trust the token contents without this server-side verification.
     */
    @CircuitBreaker(name = "googleOAuth")
    public GoogleIdToken.Payload verifyGoogleToken(String idTokenString) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance())
                .setAudience(List.of(props.getGoogle().getClientId()))
                .build();

            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null)
                throw new InvalidGoogleTokenException("Google token verification failed");

            return idToken.getPayload();
        } catch (GeneralSecurityException | IOException e) {
            log.error("Google token verification error: {}", e.getMessage());
            throw new InvalidGoogleTokenException("Could not verify Google token");
        }
    }

    /**
     * Creates or retrieves a user from a verified Google payload.
     * First-time Google users automatically get a wallet created.
     */
    @Transactional
    public User findOrCreateGoogleUser(GoogleIdToken.Payload payload) {
        String googleSub = payload.getSubject();

        return userRepo.findByProviderAndProviderId(AuthProvider.GOOGLE, googleSub)
            .orElseGet(() -> {
                // Check if an email-registered user exists with this Google email
                String email = payload.getEmail();
                Optional<User> existingByEmail = userRepo.findByEmail(email);

                if (existingByEmail.isPresent()) {
                    // Link Google account to existing email account
                    User existing = existingByEmail.get();
                    existing.setProvider(AuthProvider.GOOGLE);
                    existing.setProviderId(googleSub);
                    existing.setEmailVerified(true);
                    if (existing.getProfilePicture() == null)
                        existing.setProfilePicture((String) payload.get("picture"));
                    audit.log("GOOGLE_ACCOUNT_LINKED", "users", existing.getId(),
                              existing.getId(), null);
                    return userRepo.save(existing);
                }

                // Brand new user via Google
                User newUser = User.builder()
                    .email(email)
                    .provider(AuthProvider.GOOGLE)
                    .providerId(googleSub)
                    .firstName((String) payload.get("given_name"))
                    .lastName((String) payload.get("family_name"))
                    .profilePicture((String) payload.get("picture"))
                    .emailVerified(Boolean.TRUE.equals(payload.getEmailVerified()))
                    .status(UserStatus.ACTIVE)
                    .build();

                newUser.setRoles(Set.of(roleRepo.findByRoleCode("PASSENGER").orElseThrow()));
                User saved = userRepo.save(newUser);

                // Create wallet for every new user
                walletSvc.createWallet(saved.getId());

                audit.log("USER_CREATED_GOOGLE", "users", saved.getId(), saved.getId(), null);
                return saved;
            });
    }
}
