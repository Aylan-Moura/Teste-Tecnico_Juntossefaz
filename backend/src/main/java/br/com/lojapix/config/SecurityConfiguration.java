package br.com.lojapix.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ContentSecurityPolicyHeaderWriter;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityContextRepository securityContexts() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    CsrfTokenRepository csrfTokens() {
        var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.sameSite("Lax"));
        return repository;
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain security(
        HttpSecurity http, SecurityContextRepository sessions, CsrfTokenRepository csrfTokens,
        @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors,
        @Value("${app.cors.allowed-origin:}") String allowedOrigin,
        @Value("${app.rate-limit.account:10}") int accountLimit,
        @Value("${app.rate-limit.checkout:30}") int checkoutLimit
    ) {
        var paths = PathPatternRequestMatcher.withDefaults();
        var checkoutRoutes = new OrRequestMatcher(paths.matcher(HttpMethod.POST, "/api/orders"),
            paths.matcher(HttpMethod.POST, "/api/orders/{id}/simulate"));
        var swaggerUi = new OrRequestMatcher(paths.matcher("/swagger-ui.html"), paths.matcher("/swagger-ui/**"));
        var apiPolicy = new ContentSecurityPolicyHeaderWriter(
            "default-src 'none'; frame-ancestors 'none'; base-uri 'none'");
        var swaggerPolicy = new ContentSecurityPolicyHeaderWriter(
            "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                + "connect-src 'self'; frame-ancestors 'none'; base-uri 'none'");
        var corsSource = apiCors(allowedOrigin.strip());
        return http
            .cors(cors -> cors.configurationSource(corsSource))
            .headers(headers -> headers
                .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(new NegatedRequestMatcher(swaggerUi), apiPolicy))
                .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(swaggerUi, swaggerPolicy))
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER))
                .addHeaderWriter(new StaticHeadersWriter(
                    "Permissions-Policy", "camera=(), microphone=(), geolocation=()")))
            .addFilterAfter(new ApiRateLimitFilter(errors, checkoutRoutes, accountLimit, checkoutLimit), CsrfFilter.class)
            .securityContext(context -> context.securityContextRepository(sessions))
            .requestCache(cache -> cache.disable())
            .csrf(csrf -> csrf.csrfTokenRepository(csrfTokens)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers(request -> checkoutRoutes.matches(request)
                    && SecurityContextHolder.getContext().getAuthentication() == null))
            .authorizeHttpRequests(routes -> routes.requestMatchers(HttpMethod.GET, "/api/orders", "/api/products").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/orders").authenticated()
                .anyRequest().permitAll())
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, failure) ->
                    resolve(errors, request, response, HttpStatus.UNAUTHORIZED, "Entre na sua conta para continuar."))
                .accessDeniedHandler((request, response, failure) ->
                    resolve(errors, request, response, HttpStatus.FORBIDDEN, "Solicitação não autorizada.")))
            .logout(logout -> logout
                .logoutRequestMatcher(paths.matcher(HttpMethod.POST, "/api/auth/logout"))
                .logoutSuccessHandler((request, response, authentication) ->
                    response.setStatus(HttpServletResponse.SC_NO_CONTENT)))
            .build();
    }

    private static UrlBasedCorsConfigurationSource apiCors(String origin) {
        var config = new CorsConfiguration();
        if (!origin.isEmpty()) {
            var uri = URI.create(origin);
            int port = uri.getPort();
            if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getRawUserInfo() != null || !uri.getRawPath().isEmpty()
                || uri.getRawQuery() != null || uri.getRawFragment() != null || port == 0 || port > 65535
                || !uri.getRawAuthority().equals(uri.getHost() + (port == -1 ? "" : ":" + port))) {
                throw new IllegalArgumentException("CORS_ALLOWED_ORIGIN deve ser uma origem HTTP(S) sem caminho.");
            }
            config.setAllowedOrigins(List.of(origin));
        }
        config.setAllowedMethods(List.of("GET", "POST"));
        config.setAllowedHeaders(List.of("Content-Type", "Idempotency-Key", "X-XSRF-TOKEN", "X-Account-Checkout"));
        config.setExposedHeaders(List.of("Location", "Retry-After", "X-Request-Id"));
        config.setAllowCredentials(true);
        config.setMaxAge(600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private static void resolve(
        HandlerExceptionResolver errors, HttpServletRequest request, HttpServletResponse response,
        HttpStatus status, String detail
    ) {
        errors.resolveException(request, response, null, new ResponseStatusException(status, detail));
    }
}
