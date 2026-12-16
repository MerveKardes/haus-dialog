package de.mervekardes.backend.security;

import de.mervekardes.backend.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String TENANT = Role.TENANT.name();
    private static final String MANAGER = Role.MANAGER.name();
    private static final String CRAFTSMAN = Role.CRAFTSMAN.name();

    private final JsonSecurityErrorHandler errorHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth

                        // AUTH
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()

                        // TICKETS
                        .requestMatchers(HttpMethod.GET,
                                "/api/tickets",
                                "/api/tickets/*",
                                "/api/tickets/*/comments"
                        ).hasAnyRole(TENANT, MANAGER, CRAFTSMAN)

                        .requestMatchers(HttpMethod.POST, "/api/tickets")
                        .hasRole(TENANT)

                        .requestMatchers(HttpMethod.PUT, "/api/tickets/*")
                        .hasRole(TENANT)

                        .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/assignee")
                        .hasRole(MANAGER)

                        .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/status")
                        .hasAnyRole(MANAGER, CRAFTSMAN)

                        .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/appointment")
                        .hasAnyRole(MANAGER, CRAFTSMAN)

                        .requestMatchers(HttpMethod.PUT, "/api/tickets/*/appointment-proposals")
                        .hasAnyRole(MANAGER, CRAFTSMAN)

                        .requestMatchers(HttpMethod.POST, "/api/tickets/*/comments")
                        .hasAnyRole(TENANT, MANAGER, CRAFTSMAN)

                        // CRAFTSMEN
                        .requestMatchers(HttpMethod.GET, "/api/craftsmen")
                        .hasRole(MANAGER)

                        // ANNOUNCEMENTS
                        .requestMatchers(HttpMethod.GET, "/api/announcements")
                        .hasAnyRole(TENANT, MANAGER)

                        .requestMatchers(HttpMethod.POST, "/api/announcements")
                        .hasRole(MANAGER)

                        .requestMatchers(HttpMethod.PUT, "/api/announcements/*")
                        .hasRole(MANAGER)

                        .requestMatchers(HttpMethod.DELETE, "/api/announcements/*")
                        .hasRole(MANAGER)

                        // POSTS
                        .requestMatchers(HttpMethod.GET,
                                "/api/posts",
                                "/api/posts/*/comments"
                        ).hasAnyRole(TENANT, MANAGER)

                        .requestMatchers(HttpMethod.POST,
                                "/api/posts",
                                "/api/posts/*/comments"
                        ).hasAnyRole(TENANT, MANAGER)

                        .requestMatchers(HttpMethod.PATCH, "/api/posts/*/close")
                        .hasAnyRole(TENANT, MANAGER)

                        // RENT ACCOUNT
                        .requestMatchers(HttpMethod.GET, "/api/rent-account/me")
                        .hasRole(TENANT)

                        .requestMatchers(HttpMethod.GET, "/api/rent-account/*")
                        .hasRole(MANAGER)

                        // RENT CHARGES
                        .requestMatchers(HttpMethod.POST, "/api/rent-charges/generate")
                        .hasRole(MANAGER)

                        // PAYMENTS
                        .requestMatchers(HttpMethod.POST, "/api/payments")
                        .hasRole(MANAGER)

                        // BUILDINGS
                        .requestMatchers(HttpMethod.GET,
                                "/api/buildings",
                                "/api/buildings/*/apartments"
                        ).hasRole(MANAGER)

                        // DEFAULT API SECURITY
                        .requestMatchers("/api/**").denyAll()

                        // React frontend
                        .anyRequest().permitAll()
                )
                .csrf(csrf -> csrf.spa())
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .requestCache(RequestCacheConfigurer::disable);
        return http.build();
    }


    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}