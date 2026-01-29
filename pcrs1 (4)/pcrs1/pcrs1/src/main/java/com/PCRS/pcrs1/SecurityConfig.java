package com.PCRS.pcrs1;

import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final UserService userService;

    public SecurityConfig(UserService userService) {
        this.userService = userService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/documents/view/**",
                                "/api/documents/download/**",
                                "/api/documents/*/view",
                                "/api/documents/*/download",
                                "/api/cases/test").permitAll()
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/cases/test/**").permitAll()
                        .requestMatchers("/api/storage/**").permitAll()
                        .requestMatchers("/api/cases/**").hasAnyRole("ADMIN", "INVESTIGATOR", "DESK_OFFICER", "SUPERVISOR")
                        .requestMatchers("/api/parties/**").hasAnyRole("ADMIN", "INVESTIGATOR", "DESK_OFFICER", "SUPERVISOR")
                        .requestMatchers("/api/users/**").hasAnyRole("ADMIN", "SUPERVISOR")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .addFilterAfter(new UserSyncFilter(userService), AuthorizationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("http://localhost:*", "http://127.0.0.1:*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "X-Requested-With"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(new Pcrs1RoleConverter());
        return converter;
    }

    static class UserSyncFilter extends OncePerRequestFilter {

        private final UserService userService;

        UserSyncFilter(UserService userService) {
            this.userService = userService;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain filterChain) throws ServletException, IOException {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            if (authentication instanceof JwtAuthenticationToken jwtAuth && authentication.isAuthenticated()) {
                String username = authentication.getName();
                if (username != null && !username.isBlank()) {
                    User existing = userService.getByUsername(username);
                    if (existing == null) {
                        Jwt jwt = jwtAuth.getToken();
                        String firstName = jwt.getClaim("given_name");
                        String lastName = jwt.getClaim("family_name");

                        String role = authentication.getAuthorities().stream()
                                .map(GrantedAuthority::getAuthority)
                                .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                                .findFirst()
                                .orElse("USER");

                        User toSave = new User();
                        toSave.setUserId(jwt.getSubject()); // Use Keycloak Subject ID
                        toSave.setUsername(username);
                        toSave.setFirstName(firstName != null ? firstName : username);
                        toSave.setLastName(lastName != null ? lastName : "User");
                        toSave.setRole(role);
                        toSave.setPassword("EXTERNAL_AUTH");

                        userService.save(toSave);
                    }
                }
            }

            filterChain.doFilter(request, response);
        }
    }
}
