package com.ugne.movieroulette.service;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class RoomAccessService {

    // Laikinas sprendimas iki 5 uzduoties: kambario organizacija ir dalyviu savininkai RAM.
    // Kambario kodas -> organizacijos ID + dalyvio ID -> prisijungimo vardas.
    private record RoomOwnership(
            Long organizationId,
            ConcurrentMap<String, String> participantOwners
    ) {
    }

    private final ConcurrentMap<String, RoomOwnership> ownershipByRoom =
            new ConcurrentHashMap<>();

    private final OrganizationAccessService organizationAccessService;
    private final AppUserRepository appUserRepository;
    private final OrganizationMembershipRepository membershipRepository;

    public RoomAccessService(
            OrganizationAccessService organizationAccessService,
            AppUserRepository appUserRepository,
            OrganizationMembershipRepository membershipRepository
    ) {
        this.organizationAccessService = organizationAccessService;
        this.appUserRepository = appUserRepository;
        this.membershipRepository = membershipRepository;
    }

    // Jeigu naudotojas priklauso tik vienai organizacijai, pasirenkame ja automatiskai.
    // Jeigu priklauso kelioms, kuriant kambari reikia nurodyti ?organizationId=...
    @Transactional(readOnly = true)
    public Long chooseOrganization(Authentication authentication, Long requestedOrganizationId) {
        String username = requireUsername(authentication);

        if (requestedOrganizationId != null) {
            organizationAccessService.requireMember(authentication, requestedOrganizationId);
            return requestedOrganizationId;
        }

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        List<OrganizationMembership> memberships = membershipRepository.findByUser_Id(user.getId());

        if (memberships.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Naudotojas nepriklauso jokiai organizacijai");
        }
        if (memberships.size() > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pasirinkite organizacija: POST /api/rooms?organizationId=ID");
        }

        Long organizationId = memberships.get(0).getOrganization().getId();
        organizationAccessService.requireMember(authentication, organizationId);
        return organizationId;
    }

    // Iskvieciame tik PO to, kai RoomService sukuria kambari ir pirma dalyvi.
    public void registerCreatedRoom(
            Authentication authentication,
            String roomCode,
            String participantId,
            Long organizationId
    ) {
        String username = requireUsername(authentication);
        organizationAccessService.requireMember(authentication, organizationId);

        RoomOwnership ownership = new RoomOwnership(
                organizationId, new ConcurrentHashMap<>());
        ownership.participantOwners().put(participantId, username);

        if (ownershipByRoom.putIfAbsent(roomCode, ownership) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Kambario kodas jau naudojamas");
        }
    }

    // Kiekvienoje uzklausoje is naujo tikrinama NARYSTE MySQL, o ne pasitikima URL.
    public void requireRoomMember(Authentication authentication, String roomCode) {
        RoomOwnership ownership = getOwnership(roomCode);
        organizationAccessService.requireMember(authentication, ownership.organizationId());
    }

    // Dalyvio ID zinojimas nesuteikia teises veikti kito naudotojo vardu.
    public void requireParticipantOwner(
            Authentication authentication,
            String roomCode,
            String participantId
    ) {
        requireRoomMember(authentication, roomCode);
        String username = requireUsername(authentication);
        String owner = getOwnership(roomCode).participantOwners().get(participantId);

        if (owner == null || !owner.equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Negalite keisti kito dalyvio busenos");
        }
    }

    // Registruojame dalyvio savininka PO sekmingo prisijungimo prie kambario.
    public void registerJoinedParticipant(
            Authentication authentication,
            String roomCode,
            String participantId
    ) {
        requireRoomMember(authentication, roomCode);
        String username = requireUsername(authentication);
        String existing = getOwnership(roomCode).participantOwners()
                .putIfAbsent(participantId, username);

        if (existing != null && !existing.equals(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Dalyvio ID jau priskirtas kitam naudotojui");
        }
    }

    // Kvieciame tik PO sekmingo RoomService.leaveRoom().
    public void unregisterParticipant(String roomCode, String participantId) {
        RoomOwnership ownership = ownershipByRoom.get(roomCode);
        if (ownership == null) {
            return;
        }
        ownership.participantOwners().remove(participantId);

        // Jei nebeliko dalyviu, pasaliname ir laikina organizacijos susiejima.
        if (ownership.participantOwners().isEmpty()) {
            ownershipByRoom.remove(roomCode, ownership);
        }
    }

    private RoomOwnership getOwnership(String roomCode) {
        RoomOwnership ownership = ownershipByRoom.get(roomCode);
        if (ownership == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Kambarys nerastas arba nebeturi priskirtos organizacijos");
        }
        return ownership;
    }

    private String requireUsername(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return authentication.getName();
    }
}
