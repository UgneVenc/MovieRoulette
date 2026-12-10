package com.ugne.movieroulette.config;

import com.ugne.movieroulette.service.RoomAccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RoomOrganizationInterceptor implements HandlerInterceptor {

    private final RoomAccessService roomAccessService;

    public RoomOrganizationInterceptor(RoomAccessService roomAccessService) {
        this.roomAccessService = roomAccessService;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) {
        String path = request.getServletPath();
        String prefix = "/api/rooms/";

        // POST /api/rooms neturi kambario kodo; jis tikrinamas RoomController.createRoom().
        if (!path.startsWith(prefix)) {
            return true;
        }

        String remaining = path.substring(prefix.length());
        String[] parts = remaining.split("/");
        if (parts.length == 0 || parts[0].isBlank()) {
            return true;
        }

        String roomCode = parts[0];
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // Galioja visiems /api/rooms/{code}/... adresams, TAIP PAT rekomendacijoms.
        roomAccessService.requireRoomMember(authentication, roomCode);

        // Neleidziame keisti svetimo dalyvio ready, preferences ar istrinti jo is kambario.
        if (parts.length >= 3 && "participants".equals(parts[1])) {
            roomAccessService.requireParticipantOwner(authentication, roomCode, parts[2]);
        }

        return true;
    }
}
