
package com.yogii.gstsmartbill;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordHashTest {

    @Test
    void generatePasswordHash() {

        PasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        String newPassword = "SmartBill@2026";

        String hash = passwordEncoder.encode(newPassword);

        System.out.println("BCrypt Hash: " + hash);

        System.out.println(
                "Verification: " +
                        passwordEncoder.matches(newPassword, hash)
        );
    }
}
