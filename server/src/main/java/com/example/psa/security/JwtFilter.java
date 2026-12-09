package com.example.psa.security;

import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    /** Mobile: a renewed token comes back in this response header instead of a cookie. */
    public static final String RENEWED_TOKEN_HEADER = "X-Access-Token";
    private static final String BEARER = "Bearer ";

    private final JwtUtil jwtUtil;
    private final SessionService sessionService;
    private final AuthCookieFactory cookieFactory;

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain) throws ServletException, IOException {
        // mobile sends "Authorization: Bearer <jwt>", the web app sends the cookie
        String bearer = readBearer(req);
        boolean fromHeader = bearer != null;
        String token = fromHeader ? bearer : readCookie(req);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            JwtUtil.ParsedToken parsed = jwtUtil.parsedToken(token);

            switch (parsed.status()) {
                case VALID -> sessionService.findActiveUser(parsed.claims().sessionId())
                        .ifPresentOrElse(
                                user -> authenticate(new TokenClaims(user.getId(), parsed.claims().sessionId(), user.getUsername(), user.getRole()), req),
                                () -> clearCookies(res, fromHeader)
                        );
                case EXPIRED -> refresh(parsed.claims(), fromHeader, req, res);
                case INVALID -> clearCookies(res, fromHeader);
            }
        }
        chain.doFilter(req, res);
    }

    /** True when the request authenticates with a Bearer header (mobile), which can't be sent cross-site. */
    public static boolean hasBearer(HttpServletRequest req) {
        return readBearer(req) != null;
    }

    private static String readBearer(HttpServletRequest req) {
        String h = req.getHeader(HttpHeaders.AUTHORIZATION);
        if (h == null || !h.regionMatches(true, 0, BEARER, 0, BEARER.length())) return null;
        String t = h.substring(BEARER.length()).trim();
        return t.isEmpty() ? null : t;
    }

    private void refresh(TokenClaims old, boolean fromHeader, HttpServletRequest req, HttpServletResponse res){
        sessionService.refresh(old.sessionId()).ifPresentOrElse(user -> {
            String newJwt = jwtUtil.generateToken(
                    user.getId(),
                    old.sessionId(),
                    user.getUsername(),
                    user.getRole()
            );
            if (fromHeader) {
                res.setHeader(RENEWED_TOKEN_HEADER, newJwt);
            } else {
                res.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.create(newJwt).toString());
            }

        authenticate(new TokenClaims(
                user.getId(),
                old.sessionId(),
                user.getUsername(),
                user.getRole()),
                req
        );
        }, () -> clearCookies(res, fromHeader));
    }

    private void authenticate(TokenClaims claims, HttpServletRequest req) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + claims.role().name()));
        var auth = new UsernamePasswordAuthenticationToken(claims, null, authorities);
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (AuthCookieFactory.COOKIE_NAME.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private void clearCookies(HttpServletResponse res, boolean fromHeader) {
        if (fromHeader) return;   // mobile has no cookie to clear; the 401 tells it to sign in again
        res.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.clear().toString());
    }
}