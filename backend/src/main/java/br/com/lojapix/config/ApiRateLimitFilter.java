package br.com.lojapix.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

final class ApiRateLimitFilter extends OncePerRequestFilter {
    private static final int MAX_CLIENTS = 4096;

    private final RequestMatcher accountRoutes;
    private final RequestMatcher checkoutRoutes;
    private final ClientRateLimiter accounts;
    private final ClientRateLimiter checkout;
    private final HandlerExceptionResolver errors;

    ApiRateLimitFilter(
        HandlerExceptionResolver errors, RequestMatcher checkoutRoutes, int accountLimit, int checkoutLimit
    ) {
        this.errors = errors;
        var paths = PathPatternRequestMatcher.withDefaults();
        this.accountRoutes = new OrRequestMatcher(paths.matcher(HttpMethod.POST, "/api/auth/login"),
            paths.matcher(HttpMethod.POST, "/api/auth/register"));
        this.checkoutRoutes = checkoutRoutes;
        this.accounts = new ClientRateLimiter(accountLimit, MAX_CLIENTS, System::nanoTime);
        this.checkout = new ClientRateLimiter(checkoutLimit, MAX_CLIENTS, System::nanoTime);
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request, HttpServletResponse response, FilterChain chain
    ) throws ServletException, IOException {
        long retryAfter = 0;
        if (accountRoutes.matches(request)) {
            retryAfter = accounts.retryAfterSeconds(request.getRemoteAddr());
        } else if (checkoutRoutes.matches(request)) {
            retryAfter = checkout.retryAfterSeconds(request.getRemoteAddr());
        }
        if (retryAfter == 0) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        errors.resolveException(request, response, null, new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
            "Limite de requisições atingido. Aguarde antes de tentar novamente."));
    }
}
