package br.com.lojapix.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Conta")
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
    @Operation(summary = "Consultar sessão e obter token CSRF",
        description = "Retorna o e-mail autenticado ou null e disponibiliza o cookie XSRF-TOKEN.")
    @ApiResponse(responseCode = "200", description = "Sessão consultada", useReturnTypeSchema = true)
    ResponseEntity<Session> session(
        @Parameter(hidden = true) @AuthenticationPrincipal AccountIdentity account,
        @Parameter(hidden = true) CsrfToken token
    ) {
        token.getToken();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new Session(account == null ? null : account.email()));
    }

    @PostMapping("/register")
    @Operation(summary = "Cadastrar conta",
        description = "Use dados fictícios. A senha exige pelo menos 12 caracteres e aceita até 72 bytes. Envie X-XSRF-TOKEN.")
    @ApiResponse(responseCode = "201", description = "Conta cadastrada", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
    ResponseEntity<Session> register(@Valid @RequestBody Credentials credentials) {
        var account = accounts.register(credentials.email(), credentials.password());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
            .body(new Session(account.email()));
    }

    @PostMapping("/login")
    @Operation(summary = "Entrar na conta",
        description = "Exige X-XSRF-TOKEN. Inicia a sessão do navegador e renova o token CSRF.")
    @ApiResponse(responseCode = "200", description = "Sessão iniciada", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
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
        @Schema(example = "cliente@example.test") @NotBlank @Email @Size(max = 254) String email,
        @Schema(format = "password", example = "senha-ficticia-de-teste")
        @NotBlank @Size(min = 12, max = 72) String password
    ) {
        @AssertTrue
        @Schema(hidden = true)
        public boolean isPasswordLengthSupported() {
            return AccountService.isSupportedPassword(password);
        }
    }

    record Session(String email) {
    }
}
