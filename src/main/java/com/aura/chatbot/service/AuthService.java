package com.aura.chatbot.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    public record User(String id, String username, String email, String salt, String passwordHash, String role) {}

    private final Map<String, User> usersById = new ConcurrentHashMap<>();
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, User> usersByEmail = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @Value("${aura.auth.jwt-secret:aura-java-production-secret-key-2026}")
    private String jwtSecret;

    public User register(String username, String email, String password) {
        if (username == null || username.isBlank() || email == null || email.isBlank() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Username, valid email, and password (min 6 chars) are required.");
        }
        String uKey = username.trim().toLowerCase();
        String eKey = email.trim().toLowerCase();
        if (usersByUsername.containsKey(uKey)) {
            throw new IllegalArgumentException("Username is already taken.");
        }
        if (usersByEmail.containsKey(eKey)) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        String salt = generateSalt();
        String hash = hashPassword(password, salt);
        String role = usersById.isEmpty() ? "OWNER" : "USER";
        User user = new User(UUID.randomUUID().toString(), username.trim(), eKey, salt, hash, role);

        usersById.put(user.id(), user);
        usersByUsername.put(uKey, user);
        usersByEmail.put(eKey, user);
        return user;
    }

    public User login(String identifier, String password) {
        if (identifier == null || identifier.isBlank() || password == null) {
            throw new IllegalArgumentException("Username/email and password are required.");
        }
        String key = identifier.trim().toLowerCase();
        User user = usersByUsername.getOrDefault(key, usersByEmail.get(key));
        if (user == null || !hashPassword(password, user.salt()).equals(user.passwordHash())) {
            throw new IllegalArgumentException("Invalid username/email or password.");
        }
        return user;
    }

    public String createToken(User user) {
        long exp = Instant.now().plusSeconds(86400 * 7).getEpochSecond();
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payloadJson = String.format(
                "{\"sub\":\"%s\",\"username\":\"%s\",\"role\":\"%s\",\"exp\":%d}",
                user.id(), user.username().replace("\"", ""), user.role(), exp
        );
        String payload = base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String sig = hmacSha256(header + "." + payload);
        return header + "." + payload + "." + sig;
    }

    public User verifyToken(String token) {
        if (token == null || token.isBlank()) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;
        String expectedSig = hmacSha256(parts[0] + "." + parts[1]);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String sub = extractJsonField(payload, "sub");
        return sub != null ? usersById.get(sub) : null;
    }

    private String generateSalt() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] hashed = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashed);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return base64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String extractJsonField(String json, String field) {
        String key = "\"" + field + "\":\"";
        int idx = json.indexOf(key);
        if (idx < 0) return null;
        int start = idx + key.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : null;
    }
}
