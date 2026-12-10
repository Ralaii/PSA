package com.example.psa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.SessionManagementFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import com.example.psa.security.CsrfCookieFilter;
import com.example.psa.security.JwtFilter;
import com.example.psa.security.RateLimitFilter;
import com.example.psa.security.RestAccessDeniedHandler;
import com.example.psa.security.RestAuthenticationEntryPoint;

import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    /** Reachable without signing in (and without a CSRF token: there is no session to ride on yet). */
    private static final String[] PUBLIC_POSTS = {
            "/api/auth/login", "/api/auth/token", "/api/auth/logout",
            // Self-registration is off (accounts come from invite links); anything not listed
            // here or below is denied, so this blocks it. Put it back to turn sign-up on again.
            // "/api/auth/register",
            "/api/auth/invitations/*/accept",
            "/api/auth/password/forgot",
            "/api/auth/password/reset/*",
            "/api/auth/email/resend",
            "/api/auth/email/verify/*"
    };

    private final JwtFilter jwtFilter;
    private final RateLimitFilter rateLimitFilter;
    private final CorsConfigurationSource corsConfigurationSource;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(cookieCsrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .ignoringRequestMatchers(PUBLIC_POSTS)
                        // mobile: a Bearer header can't be attached cross-site (CORS doesn't allow
                        // Authorization from other origins), so CSRF can't happen on those requests
                        .ignoringRequestMatchers(JwtFilter::hasBearer)
                )
                .sessionManagement( session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, PUBLIC_POSTS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/invitations/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/password/reset/*").permitAll()
//                        .requestMatchers("/api/applicant/**").hasAnyRole("APPLICANT")
                        .requestMatchers("/api/user/**").authenticated()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/auth/email/status").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/auth/email/send").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/auth/email").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/auth/password", "/api/auth/username").authenticated()
                        .requestMatchers("/api/admin/**").hasAnyRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/branch/**").authenticated()
                        .requestMatchers("/api/document/**").authenticated()
                        .requestMatchers("/api/positions/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers("/api/settings/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(
                                "/api/dashboard/**",
                                "/api/contracts/**",
                                "/api/employees/**",
                                "/api/project/**",
                                "/api/hr/**"
                        ).hasAnyRole("ADMIN", "HR")

                        .anyRequest().denyAll()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, JwtFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), SessionManagementFilter.class);

        return http.build();
    }

    // Both filters are @Component, so Spring Boot would ALSO register them in the servlet
    // container's filter chain. Disable that so they only run inside the security chain.
    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter filter) {
        FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * The Super Admin can do everything an Admin can, so every hasRole('ADMIN') /
     * hasAnyRole('ADMIN', 'HR') check (URLs and @PreAuthorize) lets them through too.
     */
    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("ROLE_SUPERADMIN > ROLE_ADMIN");
    }

    @Value("${app.cookie.secure:true}")
    private boolean secureCookies;

    private CookieCsrfTokenRepository cookieCsrfTokenRepository() {
        CookieCsrfTokenRepository repo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repo.setCookieCustomizer(c -> c.sameSite("Lax").secure(secureCookies));
        return repo;
    }
}