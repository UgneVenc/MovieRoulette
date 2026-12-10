package com.ugne.movieroulette.saas;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Apsaugo nuo senojo /api/rooms RAM kelio naudojimo; vietoje jo /api/v2/rooms. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class LegacyRoomApiFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.equals("/api/rooms") || path.startsWith("/api/rooms/")) {
            response.sendError(HttpServletResponse.SC_GONE,
                    "Senas RAM kambariu API isjungtas; naudokite /api/v2/rooms");
            return;
        }
        chain.doFilter(request, response);
    }
}
