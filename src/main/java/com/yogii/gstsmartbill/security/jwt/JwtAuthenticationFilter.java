
package com.yogii.gstsmartbill.security.jwt;

import com.yogii.gstsmartbill.entity.User;
import com.yogii.gstsmartbill.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // No token: continue to Spring Security.
        // SecurityConfig will return 401 for protected endpoints.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            sendUnauthorized(response, "Bearer token is empty");
            return;
        }

        try {

            // Extract JWT claims
            Claims claims = jwtService.extractAllClaims(token);

            String email = claims.getSubject();

            Number tenantIdValue =
                    claims.get("tenantId", Number.class);

            if (email == null || tenantIdValue == null) {

                sendUnauthorized(response, "Invalid JWT claims");
                return;
            }

            Long tenantId = tenantIdValue.longValue();

            // Find user using both email and tenant ID
            User user = userRepository
                    .findByEmailAndTenant_Id(email, tenantId)
                    .orElse(null);

            if (user == null || !jwtService.isTokenValid(token, user)) {

                sendUnauthorized(
                        response,
                        "Invalid or expired token"
                );

                return;
            }

            // Set authenticated user in SecurityContext
            if (SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

                SimpleGrantedAuthority authority =
                        new SimpleGrantedAuthority(
                                "ROLE_" + user.getRole().name()
                        );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user,
                                null,
                                List.of(authority)
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContext context =
                        SecurityContextHolder.createEmptyContext();

                context.setAuthentication(authentication);

                SecurityContextHolder.setContext(context);
            }

        } catch (JwtException | IllegalArgumentException ex) {

            SecurityContextHolder.clearContext();

            sendUnauthorized(
                    response,
                    "Invalid or expired JWT"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }

    // Standardized 401 response for invalid JWT
    private void sendUnauthorized(
            HttpServletResponse response,
            String message) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");

        response.getWriter().write(
                """
                {
                    "success": false,
                    "message": "%s"
                }
                """.formatted(message)
        );
    }
}
