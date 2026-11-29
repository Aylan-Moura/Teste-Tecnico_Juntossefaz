package br.com.lojapix.auth;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class AccountService implements AuthenticationManager {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String dummyHash;

    AccountService(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    AccountIdentity register(String email, String password) {
        var account = new Account(normalizedEmail(email), passwords.encode(password));
        try {
            return accounts.saveAndFlush(account).identity();
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta para este e-mail.");
        }
    }

    @Override
    public Authentication authenticate(Authentication request) {
        String email = normalizedEmail(request.getName());
        String password = (String) request.getCredentials();
        var account = accounts.findByEmail(email);
        String hash = account.map(Account::passwordHash).orElse(dummyHash);
        if (!passwords.matches(password, hash) || account.isEmpty()) {
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }
        return UsernamePasswordAuthenticationToken.authenticated(account.orElseThrow().identity(), null, List.of());
    }

    private static String normalizedEmail(String value) {
        String email = value.toLowerCase(Locale.ROOT);
        if (email.length() > 254) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um e-mail válido.");
        }
        return email;
    }

    static boolean isSupportedPassword(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
