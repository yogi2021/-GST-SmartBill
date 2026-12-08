
package com.yogii.gstsmartbill.service;

import com.yogii.gstsmartbill.dto.LoginRequest;
import com.yogii.gstsmartbill.dto.LoginResponse;
import com.yogii.gstsmartbill.entity.Tenant;
import com.yogii.gstsmartbill.entity.User;
import com.yogii.gstsmartbill.repository.TenantRepository;
import com.yogii.gstsmartbill.repository.UserRepository;
import com.yogii.gstsmartbill.security.jwt.JwtService;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            TenantRepository tenantRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        // 1. Validate request
        if (request == null
                || request.getShopEmail() == null
                || request.getUserEmail() == null
                || request.getPassword() == null) {

            throw new BadCredentialsException(
                    "Invalid login credentials"
            );
        }

        // 2. Normalize emails
        String shopEmail = request.getShopEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String userEmail = request.getUserEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (shopEmail.isEmpty()
                || userEmail.isEmpty()
                || request.getPassword().isEmpty()) {

            throw new BadCredentialsException(
                    "Invalid login credentials"
            );
        }

        // 3. Find tenant using shop email
        Tenant tenant = tenantRepository
                .findByEmail(shopEmail)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid login credentials"
                        )
                );

        // 4. Find user inside the selected tenant
        User user = userRepository
                .findByEmailAndTenant_Id(
                        userEmail,
                        tenant.getId()
                )
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid login credentials"
                        )
                );

        // 5. Verify password
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new BadCredentialsException(
                    "Invalid login credentials"
            );
        }

        // 6. Generate JWT
        String token = jwtService.generateToken(user);

        // 7. Return login response
        return new LoginResponse(
                token,
                user.getId(),
                tenant.getId(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
