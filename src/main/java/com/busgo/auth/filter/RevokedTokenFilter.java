package com.busgo.auth.filter;

import com.busgo.auth.service.TokenService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class RevokedTokenFilter extends OncePerRequestFilter {
    private final TokenService tokenSvc;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String authHeader = req.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = tokenSvc.parseToken(token);
                String jti = claims.getId();
                if (tokenSvc.isRevoked(jti)) {
                    res.setStatus(HttpStatus.UNAUTHORIZED.value());
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        chain.doFilter(req, res);
    }
}
