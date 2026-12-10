package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.saas.TenantRoomDtos.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kambario būsena saugoma MySQL duomenų bazėje.
 * Serverio atmintyje nesaugomos naudotojų sesijos
 * arba kambarių duomenys.
 */
@Service
public class TenantRoomJdbcService {

    private static final String ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final SecureRandom random = new SecureRandom();

    private final JdbcTemplate db;
    private final TenantIdentityService identity;

    public TenantRoomJdbcService(
            JdbcTemplate db,
            TenantIdentityService identity
    ) {
        this.db = db;
        this.identity = identity;
    }

    // ========================================
    // KAMBARIO SUKŪRIMAS
    // ========================================

    @Transactional
    public JoinResponse create(
            Authentication auth,
            Long requestedOrganizationId
    ) {
        long organizationId = identity.selectOrganization(
                auth, requestedOrganizationId
        );

        long userId = identity.currentUserId(auth);
        String username = auth.getName();

        for (int attempt = 0; attempt < 30; attempt++) {

            String code = generateCode();

            Integer existing = db.queryForObject(
                    "SELECT COUNT(*) FROM saas_rooms WHERE code = ?",
                    Integer.class,
                    code
            );

            if (existing != null && existing > 0) {
                continue;
            }

            try {
                db.update(
                        "INSERT INTO saas_rooms " +
                                "(code, organization_id) VALUES (?, ?)",
                        code,
                        organizationId
                );

                String participantId =
                        UUID.randomUUID().toString();

                db.update(
                        "INSERT INTO saas_room_participants " +
                                "(id, room_code, user_id, display_name, " +
                                "creator, ready, preferences_submitted) " +
                                "VALUES (?, ?, ?, ?, TRUE, FALSE, FALSE)",
                        participantId,
                        code,
                        userId,
                        username
                );

                return new JoinResponse(code, participantId);

            } catch (DuplicateKeyException collision) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Kambario kodo kolizija, bandykite dar kartą",
                        collision
                );
            }
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Nepavyko sugeneruoti unikalaus kodo"
        );
    }

    // ========================================
    // PRISIJUNGIMAS PRIE KAMBARIO
    // ========================================

    @Transactional
    public JoinResponse join(Authentication auth, String code) {

        lockRoom(auth, code);

        long userId = identity.currentUserId(auth);

        // Jei naudotojas jau yra kambaryje,
        // grąžiname jo esamą dalyvio ID.
        List<String> existing = db.query(
                "SELECT id FROM saas_room_participants " +
                        "WHERE room_code = ? AND user_id = ? " +
                        "ORDER BY joined_at, id LIMIT 1",
                (rs, row) -> rs.getString("id"),
                code,
                userId
        );

        if (!existing.isEmpty()) {
            return new JoinResponse(code, existing.get(0));
        }

        String participantId = UUID.randomUUID().toString();

        db.update(
                "INSERT INTO saas_room_participants " +
                        "(id, room_code, user_id, display_name, " +
                        "creator, ready, preferences_submitted) " +
                        "VALUES (?, ?, ?, ?, FALSE, FALSE, FALSE)",
                participantId,
                code,
                userId,
                auth.getName()
        );

        // Pasikeitė grupės sudėtis.
        // Ankstesnis ruletės rezultatas panaikinamas.
        setSelectedMovie(code, null);

        return new JoinResponse(code, participantId);
    }

    // ========================================
    // KAMBARIO BŪSENA
    // ========================================

    @Transactional(readOnly = true)
    public RoomView room(Authentication auth, String code) {

        identity.requireMember(auth, roomOrganization(code));

        List<ParticipantView> participants = db.query(
                "SELECT id, display_name, creator, ready, " +
                        "preferences_submitted " +
                        "FROM saas_room_participants " +
                        "WHERE room_code = ? ORDER BY joined_at, id",

                (rs, row) -> new ParticipantView(
                        rs.getString("id"),
                        rs.getString("display_name"),
                        rs.getBoolean("creator"),
                        rs.getBoolean("ready"),
                        rs.getBoolean("preferences_submitted")
                ),

                code
        );

        boolean open =
                participants.size() >= 2 &&
                        participants.stream()
                                .allMatch(ParticipantView::ready);

        return new RoomView(code, open, participants);
    }

    // ========================================
    // DALYVIO PASIRUOŠIMAS
    // ========================================

    @Transactional
    public RoomView ready(
            Authentication auth,
            String code,
            String participantId,
            boolean ready
    ) {
        lockRoom(auth, code);

        requireOwner(auth, code, participantId);

        db.update(
                "UPDATE saas_room_participants " +
                        "SET ready = ? WHERE room_code = ? AND id = ?",
                ready,
                code,
                participantId
        );

        // Jeigu dalyvis nebepasiruošęs,
        // ankstesnis grupės pasirinkimas nebegalioja.
        if (!ready) {
            setSelectedMovie(code, null);
        }

        return room(auth, code);
    }

    // ========================================
    // DALYVIO PAGEIDAVIMAI
    // ========================================

    @Transactional
    public RoomView preferences(
            Authentication auth,
            String code,
            String participantId,
            PreferencesRequest preferences
    ) {
        lockRoom(auth, code);

        requireOwner(auth, code, participantId);

        RoomView state = room(auth, code);

        if (!state.preferencesOpen()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pageidavimai leidžiami tik kai visi bent " +
                            "du dalyviai pasiruošę"
            );
        }

        if (preferences == null ||
                preferences.maxDuration() < 1 ||
                preferences.maxDuration() > 600) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Neteisingas filmo trukmės limitas"
            );
        }

        if (preferences.genres() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trūksta žanrų sąrašo"
            );
        }

        // Pašalinami ankstesni pageidavimai.
        db.update(
                "DELETE FROM saas_room_genres " +
                        "WHERE participant_id = ?",
                participantId
        );

        db.update(
                "DELETE FROM saas_room_similar_movies " +
                        "WHERE participant_id = ?",
                participantId
        );

        // Išsaugomi pasirinkti žanrai.
        for (String genre : preferences.genres()
                .stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .limit(30)
                .toList()) {

            db.update(
                    "INSERT INTO saas_room_genres " +
                            "(participant_id, genre) VALUES (?, ?)",
                    participantId,
                    genre
            );
        }

        // Išsaugomi mėgstamų filmų ID.
        if (preferences.similarMovieIds() != null) {

            for (Long movieId : preferences.similarMovieIds()
                    .stream()
                    .filter(id -> id != null && id > 0)
                    .distinct()
                    .limit(30)
                    .toList()) {

                db.update(
                        "INSERT INTO saas_room_similar_movies " +
                                "(participant_id, movie_id) VALUES (?, ?)",
                        participantId,
                        movieId
                );
            }
        }

        // Išsaugoma nuotaika ir filmo trukmė.
        db.update(
                "UPDATE saas_room_participants " +
                        "SET mood = ?, max_duration = ?, " +
                        "preferences_submitted = TRUE " +
                        "WHERE room_code = ? AND id = ?",
                preferences.mood(),
                preferences.maxDuration(),
                code,
                participantId
        );

        // Pateikus pageidavimus galima sukti ruletę iš naujo.
        setSelectedMovie(code, null);

        return room(auth, code);
    }

    // ========================================
    // IŠĖJIMAS IŠ KAMBARIO
    // ========================================

    @Transactional
    public void leave(
            Authentication auth,
            String code,
            String participantId
    ) {
        lockRoom(auth, code);

        requireOwner(auth, code, participantId);

        // Pasikeičia grupės sudėtis.
        setSelectedMovie(code, null);

        db.update(
                "DELETE FROM saas_room_participants " +
                        "WHERE room_code = ? AND id = ?",
                code,
                participantId
        );

        Integer count = db.queryForObject(
                "SELECT COUNT(*) FROM saas_room_participants " +
                        "WHERE room_code = ?",
                Integer.class,
                code
        );

        // Jeigu nebeliko dalyvių, pašalinamas kambarys.
        if (count == null || count == 0) {

            db.update(
                    "DELETE FROM saas_rooms WHERE code = ?",
                    code
            );

        } else {

            Integer creators = db.queryForObject(
                    "SELECT COUNT(*) FROM saas_room_participants " +
                            "WHERE room_code = ? AND creator = TRUE",
                    Integer.class,
                    code
            );

            // Jeigu išėjo kambario kūrėjas,
            // jo vietą perima kitas dalyvis.
            if (creators == null || creators == 0) {

                List<String> remaining = db.query(
                        "SELECT id FROM saas_room_participants " +
                                "WHERE room_code = ? " +
                                "ORDER BY joined_at, id LIMIT 1",
                        (rs, n) -> rs.getString(1),
                        code
                );

                if (!remaining.isEmpty()) {

                    db.update(
                            "UPDATE saas_room_participants " +
                                    "SET creator = TRUE WHERE id = ?",
                            remaining.get(0)
                    );
                }
            }
        }
    }

    // ========================================
    // GRUPĖS PAGEIDAVIMŲ NUSKAITYMAS
    // ========================================

    /**
     * Visų kambario dalyvių pageidavimai nuskaitomi
     * trimis bendromis SQL užklausomis.
     * Taip išvengiama N+1 užklausų problemos.
     */
    @Transactional(readOnly = true)
    public List<ParticipantPreferences> submittedPreferences(
            Authentication auth,
            String code
    ) {
        RoomView state = room(auth, code);

        if (state.participants().size() < 2 ||
                !state.preferencesOpen() ||
                state.participants().stream()
                        .anyMatch(p -> !p.preferencesSubmitted())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reikia bent 2 dalyvių ir visų jų pageidavimų"
            );
        }

        // 1. Visų dalyvių žanrai.
        Map<String, List<String>> genres = new HashMap<>();

        db.query(
                "SELECT g.participant_id, g.genre " +
                        "FROM saas_room_genres g " +
                        "JOIN saas_room_participants p " +
                        "ON p.id = g.participant_id " +
                        "WHERE p.room_code = ?",

                rs -> {
                    genres.computeIfAbsent(
                            rs.getString("participant_id"),
                            ignored -> new ArrayList<>()
                    ).add(rs.getString("genre"));
                },

                code
        );

        // 2. Visų dalyvių mėgstami filmai.
        Map<String, List<Long>> similarMovies = new HashMap<>();

        db.query(
                "SELECT s.participant_id, s.movie_id " +
                        "FROM saas_room_similar_movies s " +
                        "JOIN saas_room_participants p " +
                        "ON p.id = s.participant_id " +
                        "WHERE p.room_code = ?",

                rs -> {
                    similarMovies.computeIfAbsent(
                            rs.getString("participant_id"),
                            ignored -> new ArrayList<>()
                    ).add(rs.getLong("movie_id"));
                },

                code
        );

        // 3. Visų dalyvių nuotaikos ir trukmės.
        Map<String, ParticipantPreferences> byParticipant =
                new HashMap<>();

        db.query(
                "SELECT id, mood, max_duration " +
                        "FROM saas_room_participants " +
                        "WHERE room_code = ?",

                rs -> {
                    String id = rs.getString("id");

                    byParticipant.put(
                            id,
                            new ParticipantPreferences(
                                    genres.getOrDefault(
                                            id, List.of()
                                    ),
                                    rs.getString("mood"),
                                    rs.getInt("max_duration"),
                                    similarMovies.getOrDefault(
                                            id, List.of()
                                    )
                            )
                    );
                },

                code
        );

        List<ParticipantPreferences> result = new ArrayList<>();

        for (ParticipantView participant : state.participants()) {

            ParticipantPreferences preference =
                    byParticipant.get(participant.id());

            if (preference == null ||
                    preference.maxDuration() < 1) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Bent vieno dalyvio pageidavimai neteisingi"
                );
            }

            result.add(preference);
        }

        return result;
    }

    // ========================================
    // ORGANIZACIJOS NUSTATYMAS
    // ========================================

    @Transactional(readOnly = true)
    public long roomOrganization(String code) {

        try {
            return db.queryForObject(
                    "SELECT organization_id FROM saas_rooms " +
                            "WHERE code = ?",
                    Long.class,
                    code
            );

        } catch (EmptyResultDataAccessException notFound) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Kambarys nerastas"
            );
        }
    }

    // ========================================
    // PRIEIGOS TEISIŲ TIKRINIMAS
    // ========================================

    private void requireOwner(
            Authentication auth,
            String code,
            String participantId
    ) {
        identity.requireMember(auth, roomOrganization(code));

        List<Long> owners = db.query(
                "SELECT user_id FROM saas_room_participants " +
                        "WHERE room_code = ? AND id = ?",
                (rs, n) -> rs.getLong(1),
                code,
                participantId
        );

        if (owners.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Dalyvis nerastas"
            );
        }

        if (owners.get(0) != identity.currentUserId(auth)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Negalima valdyti kito naudotojo dalyvio ID"
            );
        }
    }

    public void requireParticipant(
            Authentication auth,
            String code
    ) {
        long userId = identity.currentUserId(auth);

        Integer count = db.queryForObject(
                "SELECT COUNT(*) FROM saas_room_participants " +
                        "WHERE room_code = ? AND user_id = ?",
                Integer.class,
                code,
                userId
        );

        if (count == null || count == 0) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Pirmiausia prisijunk prie kambario"
            );
        }
    }

    // ========================================
    // GRUPĖS RULETĖ
    // ========================================

    /**
     * Užrakinamas kambario įrašas vykdomos transakcijos metu.
     * Taip du naudotojai negali vienu metu išrinkti
     * dviejų skirtingų filmų.
     */
    public void lockRoom(Authentication auth, String code) {

        try {
            Long organizationId = db.queryForObject(
                    "SELECT organization_id FROM saas_rooms " +
                            "WHERE code = ? FOR UPDATE",
                    Long.class,
                    code
            );

            identity.requireMember(auth, organizationId);

        } catch (EmptyResultDataAccessException e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Kambarys nerastas"
            );
        }
    }

    /**
     * Grąžina anksčiau išrinkto filmo ID.
     * Jeigu filmas dar neišrinktas, grąžinama null.
     */
    public Long getSelectedMovieId(String code) {

        return db.queryForObject(
                "SELECT selected_movie_id FROM saas_rooms " +
                        "WHERE code = ? FOR UPDATE",
                Long.class,
                code
        );
    }

    /**
     * Išsaugo bendrą grupės filmą.
     * Perdavus null, ruletės rezultatas panaikinamas.
     */
    public void setSelectedMovie(String code, Long movieId) {

        db.update(
                "UPDATE saas_rooms SET selected_movie_id = ? " +
                        "WHERE code = ?",
                movieId,
                code
        );
    }

    // ========================================
    // KAMBARIO KODO GENERAVIMAS
    // ========================================

    private String generateCode() {

        StringBuilder code = new StringBuilder(5);

        for (int i = 0; i < 5; i++) {

            code.append(
                    ALPHABET.charAt(
                            random.nextInt(ALPHABET.length())
                    )
            );
        }

        return code.toString();
    }
}