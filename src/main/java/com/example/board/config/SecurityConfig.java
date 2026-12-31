package com.example.board.config;

import com.example.board.dto.ApiErrorResponse;
import com.example.board.service.MemberService;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper mapper,
            InMemoryUserDetailsManager legacyUsers, MemberService members,
            PasswordEncoder encoder) throws Exception {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(username ->
                legacyUsers.userExists(username) ? legacyUsers.loadUserByUsername(username)
                        : members.loadDatabaseUser(username));
        provider.setPasswordEncoder(encoder);
        AuthenticationEntryPoint unauthorized = (request, response, exception) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Realm\"");
            writeError(response, mapper, HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
        };

        return http
                .authenticationProvider(provider)
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/v2/members").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v2/admin/members", "/api/v2/admin/members/{memberId}")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v2/admin/members/{memberId}")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v2/members/me", "/api/v2/members/{memberId}")
                        .authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v2/members/me", "/api/v2/members/me/password")
                        .authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/v2/members/me")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v2/posts", "/api/v2/posts/{postId}",
                                "/api/v2/posts/{postId}/comments", "/api/v2/posts/{postId}/comments/{commentId}").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v2/posts", "/api/v2/posts/{postId}/comments").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v2/posts/{postId}",
                                "/api/v2/posts/{postId}/comments/{commentId}",
                                "/api/v2/posts/{postId}/likes/me",
                                "/api/v2/posts/{postId}/comments/{commentId}/likes/me").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/v2/posts/{postId}",
                                "/api/v2/posts/{postId}/comments/{commentId}",
                                "/api/v2/posts/{postId}/likes/me",
                                "/api/v2/posts/{postId}/comments/{commentId}/likes/me").authenticated()
                        .requestMatchers("/api/v2", "/api/v2/**").denyAll()
                        .requestMatchers(HttpMethod.POST, "/api/posts", "/api/posts/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/posts/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/posts/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/posts", "/api/posts/**")
                        .authenticated()
                        .requestMatchers("/api", "/api/**").denyAll()
                        .anyRequest().permitAll())
                .httpBasic(basic -> basic.authenticationEntryPoint(unauthorized))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler((request, response, exception) ->
                                writeError(response, mapper, HttpStatus.FORBIDDEN, "접근 권한이 없습니다.")))
                .build();
    }

    private static void writeError(HttpServletResponse response, ObjectMapper mapper,
                                   HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getOutputStream().write(mapper.writeValueAsBytes(ApiErrorResponse.fail(status.name(), message)));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    InMemoryUserDetailsManager userDetailsService(
            @Value("${app.security.username}") String username,
            @Value("${app.security.password}") String password,
            PasswordEncoder passwordEncoder
    ) {
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("API admin credentials must not be blank");
        }

        return new InMemoryUserDetailsManager(
                User.withUsername(username)
                        .password(passwordEncoder.encode(password))
                        .roles("ADMIN")
                        .build()
        );
    }
}
