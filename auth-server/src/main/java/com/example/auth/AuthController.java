package com.example.auth;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Date;
import java.util.Map;

@RestController
public class AuthController {

    // Shared secret for HS256 (must be 256+ bits)
    // In a real app, load this from config/env
    public static final String SHARED_SECRET = "super_secret_key_which_is_very_long_for_hs256_security";

    @PostMapping("/token")
    public Map<String, String> generateToken(@RequestParam String username) throws JOSEException {
        // Create HMAC signer
        JWSSigner signer = new MACSigner(SHARED_SECRET);

        // Prepare JWT with claims set
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject(username)
                .issuer("http://localhost:9000")
                .expirationTime(Date.from(Instant.now().plusSeconds(3600))) // 1 hour
                .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claimsSet);

        // Apply the HMAC protection
        signedJWT.sign(signer);

        return Map.of("token", signedJWT.serialize());
    }
}
