package com.example.board.config;

import com.example.board.service.MemberService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;

@Configuration
public class MemberBootstrap {
    @Bean
    ApplicationRunner initializeEnvironmentMember(MemberService service,
            @Value("${app.security.username}") String username) {
        return args -> {
            try {
                service.initializeAdmin(username);
            } catch (DataIntegrityViolationException ex) {
                if (!MemberService.violates(ex, "uk_member_username_key")
                        && !MemberService.violates(ex, "uk_member_legacy_admin")) throw ex;
                // First transaction rolled back; revalidate the concurrently created identity.
                service.initializeAdmin(username);
            }
        };
    }
}
