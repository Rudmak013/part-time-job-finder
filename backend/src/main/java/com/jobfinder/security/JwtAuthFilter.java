package com.jobfinder.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Reads "Authorization: Bearer <token>", verifies it and puts the user in the security context.
 * An invalid or expired token is remembered as a request attribute so the 401 response can say why;
 * the token itself is never logged.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String TOKEN_PROBLEM = "jwtProblem";

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtService.verify(token);
                String role = claims.get("role", String.class);
                AuthUser user = new AuthUser(claims.getSubject(), claims.get("email", String.class), role);
                var auth = new UsernamePasswordAuthenticationToken(user, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (ExpiredJwtException e) {
                request.setAttribute(TOKEN_PROBLEM, "Your session has expired. Please log in again.");
            } catch (JwtException | IllegalArgumentException e) {
                request.setAttribute(TOKEN_PROBLEM, "The login token is not valid. Please log in again.");
            }
        }
        chain.doFilter(request, response);
    }
}
