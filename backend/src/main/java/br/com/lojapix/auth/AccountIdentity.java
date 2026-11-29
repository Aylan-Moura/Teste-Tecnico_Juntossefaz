package br.com.lojapix.auth;

import java.io.Serializable;
import java.security.Principal;
import java.util.UUID;

public record AccountIdentity(UUID id, String email) implements Principal, Serializable {
    @Override
    public String getName() {
        return id.toString();
    }
}
