package com.busgo.ticket.service;

import com.busgo.ticket.domain.Ticket;
import com.busgo.ticket.dto.TicketValidationResult;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QrTokenService {

    @Value("${jwt.secret}")
    private String secret;

    public String issueQrToken(String pnr, UUID bookingId) {
        try {
            JWSSigner signer = new MACSigner(secret.getBytes());

            JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject(pnr)
                .claim("bookingId", bookingId.toString())
                .issueTime(Date.from(Instant.now()))
                .build();

            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claimsSet);
            signedJWT.sign(signer);

            return signedJWT.serialize();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate signed payload", e);
        }
    }

    public TicketValidationResult verifyQrToken(String payload) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(payload);
            JWSVerifier verifier = new MACVerifier(secret.getBytes());

            if (!signedJWT.verify(verifier)) {
                return TicketValidationResult.invalid("Invalid Signature");
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            return TicketValidationResult.invalid("Valid payload logic placeholder");
        } catch (Exception e) {
            return TicketValidationResult.invalid("Malformed payload");
        }
    }
}
