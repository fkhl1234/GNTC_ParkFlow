package kr.church.parking;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    static final String ADMIN_SESSION = "PARKING_ADMIN";

    @Value("${parking.admin.username}") private String adminUsername;
    @Value("${parking.admin.password}") private String adminPassword;

    @GetMapping("/status")
    public Map<String, Object> status(HttpSession session) {
        boolean authenticated = Boolean.TRUE.equals(session.getAttribute(ADMIN_SESSION));
        return Map.of("authenticated", authenticated, "username", authenticated ? adminUsername : "");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpSession session) {
        if (!same(request.username(), adminUsername) || !same(request.password(), adminPassword)) {
            return ResponseEntity.status(401).body(Map.of("message", "아이디 또는 비밀번호가 올바르지 않습니다."));
        }
        session.setAttribute(ADMIN_SESSION, true);
        session.setMaxInactiveInterval(60 * 60 * 4);
        return ResponseEntity.ok(Map.of("authenticated", true, "username", adminUsername));
    }

    @PostMapping("/logout")
    public Map<String, Boolean> logout(HttpSession session) {
        session.invalidate();
        return Map.of("authenticated", false);
    }

    private boolean same(String input, String expected) {
        if (input == null) return false;
        return MessageDigest.isEqual(input.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    public record LoginRequest(String username, String password) {}
}
