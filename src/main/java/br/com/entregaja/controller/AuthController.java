package br.com.entregaja.controller;

import br.com.entregaja.dto.LoginRequest;
import br.com.entregaja.dto.ProfileRequest;
import br.com.entregaja.dto.RegisterRequest;
import br.com.entregaja.model.AppUser;
import br.com.entregaja.repository.AppUserRepository;
import br.com.entregaja.service.AuthTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository users;
    private final AuthTokenService tokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(AppUserRepository users, AuthTokenService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    public record AuthResponse(String token, String name, String email, String address, String phone) {}

    public record UserView(String name, String email, String address, String phone) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
        }

        AppUser user = new AppUser();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        users.save(user);

        return view(tokens.issue(email), user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        AppUser user = users.findByEmailIgnoreCase(email)
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));

        return view(tokens.issue(user.getEmail()), user);
    }

    @GetMapping("/me")
    public UserView me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return view(currentUser(authorization));
    }

    @PutMapping("/me")
    public UserView update(@RequestHeader(value = "Authorization", required = false) String authorization,
                           @Valid @RequestBody ProfileRequest request) {
        AppUser user = currentUser(authorization);
        user.setName(request.name().trim());
        user.setAddress(request.address() == null || request.address().isBlank() ? null : request.address().trim());
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        users.save(user);
        return new UserView(user.getName(), user.getEmail(), user.getAddress(), user.getPhone());
    }

    private AppUser currentUser(String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : null;
        String email = tokens.emailFrom(token);
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada. Entre novamente.");
        }
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada. Entre novamente."));
    }

    private AuthResponse view(String token, AppUser user) {
        return new AuthResponse(token, user.getName(), user.getEmail(), user.getAddress(), user.getPhone());
    }

    private UserView view(AppUser user) {
        return new UserView(user.getName(), user.getEmail(), user.getAddress(), user.getPhone());
    }
}
