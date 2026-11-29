package br.com.lojapix.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
class AccountController {
    private final AccountService accounts;
    private final SecurityContextRepository sessions;
    private final CsrfTokenRepository csrf;

    AccountController(AccountService accounts, SecurityContextRepository sessions, CsrfTokenRepository csrf) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.csrf = csrf;
    }

    @GetMapping("/session")
    ResponseEntity<Session> session(@AuthenticationPrincipal AccountIdentity account, CsrfToken token) {
        token.getToken();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new Session(account == null ? null : account.email()));
    }

    @PostMapping("/register")
    ResponseEntity<Session> register(@Valid @RequestBody Credentials credentials) {
        var account = accounts.register(credentials.email(), credentials.password());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
            .body(new Session(account.email()));
    }

    @PostMapping("/login")
    ResponseEntity<Session> login(
        @Valid @RequestBody Credentials credentials, HttpServletRequest request, HttpServletResponse response
    ) {
        Authentication authentication;
        try {
            authentication = accounts.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(credentials.email(), credentials.password()));
        } catch (BadCredentialsException failure) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, failure.getMessage());
        }
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        sessions.saveContext(context, request, response);
        csrf.saveToken(csrf.generateToken(request), request, response);
        var account = (AccountIdentity) authentication.getPrincipal();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Session(account.email()));
    }

    record Credentials(
        @NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(min = 12, max = 72) String password
    ) {
        @AssertTrue
        public boolean isPasswordLengthSupported() {
            return AccountService.isSupportedPassword(password);
        }
    }

    record Session(String email) {
    }
}
