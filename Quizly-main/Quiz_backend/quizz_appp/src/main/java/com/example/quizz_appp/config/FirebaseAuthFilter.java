package com.example.quizz_appp.config;

import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Random;

/**
 * Requires {@code Authorization: Bearer &lt;Firebase ID token&gt;} for every request except
 * CORS preflight, framework error dispatch, and optional {@link #isPublicAuthPath(String)} (login/register).
 */
@Component
public class FirebaseAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(FirebaseAuthFilter.class);

    private final UserRepository userRepository;

    public FirebaseAuthFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();

        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (isFrameworkPublicPath(uri)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (isPublicAuthPath(uri)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendUnauthorized(response);
            return;
        }

        String firebaseToken = authHeader.substring(7).trim();
        if (firebaseToken.isEmpty()) {
            sendUnauthorized(response);
            return;
        }

        final FirebaseToken decodedToken;
        try {
            decodedToken = FirebaseAuth.getInstance().verifyIdToken(firebaseToken);
        } catch (Exception e) {
            log.warn("Firebase ID token verification failed: {} ({})", e.getMessage(), e.getClass().getSimpleName());
            sendUnauthorized(response);
            return;
        }

        String uid = decodedToken.getUid();
        String email = decodedToken.getEmail();
        if (email == null || email.isBlank()) {
            sendBadRequest(response, "Email is required");
            return;
        }
        String emailTrimmed = email.trim();
        if (emailTrimmed.isEmpty()) {
            sendBadRequest(response, "Email is required");
            return;
        }

        final String emailForNewUser = emailTrimmed;

        try {
            User user = userRepository.findByFirebaseUid(uid)
                    .orElseGet(() -> {
                        User newUser = new User();
                        newUser.setFirebaseUid(uid);
                        newUser.setEmail(emailForNewUser);
                        // Do not copy Google/Firebase display name — collected in app onboarding.
                        newUser.setOnboardingComplete(Boolean.FALSE);
                        newUser.setPublicUserId(generateUniquePublicUserId());
                        newUser.setActive(true);
                        newUser.setPoints(0);
                        return userRepository.save(newUser);
                    });

            if (user.getPublicUserId() == null || user.getPublicUserId().isBlank()) {
                user.setPublicUserId(generateUniquePublicUserId());
                userRepository.save(user);
            }

            Authentication authentication =
                    new UsernamePasswordAuthenticationToken(
                            user, null, List.of());

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (Exception e) {
            // New users INSERT a row; old users only SELECT. DB errors (missing onboarding_complete column, etc.)
            // must not be reported as 401 — that looks like "bad Firebase token" and confuses debugging.
            log.error("User load/save failed for firebaseUid={}: {}", uid, e.getMessage(), e);
            sendServerError(response,
                    "Could not create or update your account. "
                            + "If this is a new sign-up, ensure the database has users.onboarding_complete "
                            + "(redeploy backend or run MySQL ALTER).");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static boolean isFrameworkPublicPath(String uri) {
        return uri.startsWith("/error");
    }

    /**
     * Reserved for backend login/register endpoints (e.g. Firebase custom token exchange).
     * All other API routes require a valid Firebase ID token.
     */
    private static boolean isPublicAuthPath(String uri) {
        return uri.startsWith("/auth/")
                || "/login".equals(uri)
                || "/register".equals(uri);
    }

    private static final String PUBLIC_ID_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PUBLIC_ID_LENGTH = 8;
    private final Random random = new Random();

    private String generateUniquePublicUserId() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder("QUIZ-");
            for (int i = 0; i < PUBLIC_ID_LENGTH; i++) {
                sb.append(PUBLIC_ID_CHARS.charAt(random.nextInt(PUBLIC_ID_CHARS.length())));
            }
            String candidate = sb.toString();
            if (!userRepository.existsByPublicUserId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate unique public user ID");
    }

    private void sendUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Invalid or expired token\"}");
    }

    private void sendBadRequest(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String jsonMessage = message == null ? "" : message.replace("\"", "\\\"");
        response.getWriter().write("{\"error\":\"Validation failed\",\"message\":\"" + jsonMessage + "\"}");
    }

    private void sendServerError(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String jsonMessage = message == null ? "" : message.replace("\"", "\\\"");
        response.getWriter().write("{\"error\":\"Server error\",\"message\":\"" + jsonMessage + "\"}");
    }
}
