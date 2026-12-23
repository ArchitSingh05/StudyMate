package study.controller;

import java.util.*;
import java.time.Instant;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import static org.springframework.http.HttpStatus.*;
import study.dto.Credentials;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;

    public AuthController(JdbcTemplate db, BCryptPasswordEncoder passwords, JwtEncoder encoder) {
        this.db = db;
        this.passwords = passwords;
        this.encoder = encoder;
    }

    private String validate(Credentials credentials) {
        String name = Objects.toString(credentials.username(), "").trim().toLowerCase(Locale.ROOT);
        String password = Objects.toString(credentials.password(), "");
        if (!name.matches("[a-z0-9_-]{3,32}") || password.length() < 10 ||
                password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72 || password.isBlank())
            throw new ResponseStatusException(BAD_REQUEST, "Use 3–32 letters, digits, _ or - and a password of 10–72 bytes.");
        return name;
    }

    @PostMapping("/register")
    public Map<String,String> register(@RequestBody Credentials input) {
        String name = validate(input);
        try {
            db.update("INSERT INTO accounts(username, password_hash) VALUES (?, ?)",
                name, passwords.encode(input.password()));
        } catch (DuplicateKeyException taken) {
            throw new ResponseStatusException(CONFLICT, "Username unavailable.");
        }
        return token(name);
    }

    @PostMapping("/login")
    public Map<String,String> login(@RequestBody Credentials input) {
        String name = validate(input);
        var hashes = db.queryForList("SELECT password_hash FROM accounts WHERE username=?", String.class, name);
        if (hashes.isEmpty() || !passwords.matches(input.password(), hashes.get(0)))
            throw new ResponseStatusException(UNAUTHORIZED, "Incorrect username or password.");
        return token(name);
    }

    private Map<String,String> token(String name) {
        Instant now = Instant.now();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var claims = JwtClaimsSet.builder().subject(name).issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
        return Map.of("username", name, "token", encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }
}
