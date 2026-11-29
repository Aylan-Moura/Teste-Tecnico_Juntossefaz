package br.com.lojapix.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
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
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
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
        @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors
    ) {
        var paths = PathPatternRequestMatcher.withDefaults();
        var guestCheckout = new OrRequestMatcher(paths.matcher(HttpMethod.POST, "/api/orders"),
            paths.matcher(HttpMethod.POST, "/api/orders/{id}/simulate"));
        return http
            .securityContext(context -> context.securityContextRepository(sessions))
            .requestCache(cache -> cache.disable())
            .csrf(csrf -> csrf.csrfTokenRepository(csrfTokens)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers(request -> guestCheckout.matches(request)
                    && SecurityContextHolder.getContext().getAuthentication() == null))
            .authorizeHttpRequests(routes -> routes.requestMatchers(HttpMethod.GET, "/api/orders").authenticated()
                .anyRequest().permitAll())
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, failure) ->
                    resolve(errors, request, response, HttpStatus.UNAUTHORIZED, "Entre para consultar suas transações."))
                .accessDeniedHandler((request, response, failure) ->
                    resolve(errors, request, response, HttpStatus.FORBIDDEN, "Solicitação não autorizada.")))
            .logout(logout -> logout
                .logoutRequestMatcher(paths.matcher(HttpMethod.POST, "/api/auth/logout"))
                .logoutSuccessHandler((request, response, authentication) ->
                    response.setStatus(HttpServletResponse.SC_NO_CONTENT)))
            .build();
    }

    private static void resolve(
        HandlerExceptionResolver errors, HttpServletRequest request, HttpServletResponse response,
        HttpStatus status, String detail
    ) {
        errors.resolveException(request, response, null, new ResponseStatusException(status, detail));
    }
}
