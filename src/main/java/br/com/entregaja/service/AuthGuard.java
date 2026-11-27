package br.com.entregaja.service;

import br.com.entregaja.model.AppUser;
import br.com.entregaja.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Autorizacao centralizada: impede que um cliente leia pedidos de outra conta. */
@Service
public class AuthGuard {
    private final AuthTokenService tokens;
    private final AppUserRepository users;

    public AuthGuard(AuthTokenService tokens, AppUserRepository users) {
        this.tokens = tokens;
        this.users = users;
    }

    public AppUser require(String authorization) {
        AppUser user = find(authorization);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada. Entre novamente.");
        }
        return user;
    }

    public AppUser find(String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : null;
        String email = tokens.emailFrom(token);
        if (email == null) return null;
        return users.findByEmailIgnoreCase(email).orElse(null);
    }

    public void requireOwner(String ownerEmail, String authorization) {
        AppUser user = require(authorization);
        if (!user.getEmail().equalsIgnoreCase(ownerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este pedido pertence a outra conta.");
        }
    }
}
