package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.model.OrganizationSettings;
import com.ugne.movieroulette.repository.MovieRepository;
import com.ugne.movieroulette.repository.OrganizationSettingsRepository;
import com.ugne.movieroulette.saas.MovieFeatureAdapter.MovieFeatures;
import com.ugne.movieroulette.saas.TenantRoomDtos.ParticipantPreferences;
import com.ugne.movieroulette.saas.TenantRoomDtos.PreferencesRequest;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TenantRecommendationsService {
    private final TenantRoomJdbcService rooms;
    private final TenantIdentityService identity;
    private final MovieRepository movieRepository;
    private final OrganizationSettingsRepository settingsRepository;
    private final MovieFeatureAdapter adapter;
    private final TenantScoringRules rules;
    private final EntityManager entityManager;

    public record ExplainedMovie(Long movieId, String title, int score, int durationMinutes) {}
    public record Explanation(Long organizationId, int genrePoints, int moodPoints,
                              List<ExplainedMovie> movies) {}
    // Katalogas yra iš MySQL atkuriami duomenys, o ne kambarių / sesijų būsena.
    // Kiekviena nauja serverio instancija, prireikus, susikuria savo katalogo kopiją.
    // Jeigu kurso metu keičiami filmai, perkrauk app ir spartinančioji kopija atsinaujins.
    private record CatalogMovie(long id, String title, MovieFeatures features) {}
    private volatile List<CatalogMovie> cachedCatalog;
    private record Ranked(long movieId, String title, int score, int duration) {}
    private record RankedBundle(int genrePoints, int moodPoints, List<Ranked> movies) {}

    public TenantRecommendationsService(TenantRoomJdbcService rooms, TenantIdentityService identity,
                                        MovieRepository movieRepository,
                                        OrganizationSettingsRepository settingsRepository,
                                        MovieFeatureAdapter adapter, TenantScoringRules rules,
                                        EntityManager entityManager) {
        this.rooms = rooms;
        this.identity = identity;
        this.movieRepository = movieRepository;
        this.settingsRepository = settingsRepository;
        this.adapter = adapter;
        this.rules = rules;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<Movie> forRoom(Authentication auth, String roomCode) {
        long organizationId = rooms.roomOrganization(roomCode);
        identity.requireMember(auth, organizationId);
        return recommend(organizationId, rooms.submittedPreferences(auth, roomCode));
    }

    @Transactional(readOnly = true)
    public Explanation explainRoom(Authentication auth, String roomCode) {
        long orgId = rooms.roomOrganization(roomCode);
        identity.requireMember(auth, orgId);
        return explain(orgId, rooms.submittedPreferences(auth, roomCode));
    }

    @Transactional(readOnly = true)
    public List<Movie> individual(Authentication auth, Long requestedOrganizationId,
                                  PreferencesRequest request) {
        long orgId = identity.selectOrganization(auth, requestedOrganizationId);
        return recommend(orgId, toIndividualPreferences(request));
    }

    @Transactional(readOnly = true)
    public Explanation explainIndividual(Authentication auth, Long requestedOrganizationId,
                                         PreferencesRequest request) {
        long orgId = identity.selectOrganization(auth, requestedOrganizationId);
        return explain(orgId, toIndividualPreferences(request));
    }

    private List<ParticipantPreferences> toIndividualPreferences(PreferencesRequest request) {
        if (request == null || request.maxDuration() < 1 || request.maxDuration() > 600
                || request.genres() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Neteisingi pageidavimai");
        }
        List<Long> similar = request.similarMovieIds() == null ? List.of() : request.similarMovieIds();
        return List.of(new ParticipantPreferences(request.genres(), request.mood(),
                request.maxDuration(), similar));
    }

    public Movie roulette(List<Movie> recommended) {
        if (recommended.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagal kriterijus filmu nerasta");
        }
        return recommended.get(ThreadLocalRandom.current().nextInt(recommended.size()));
    }

    @Transactional(readOnly = true)
    public List<Movie> recommend(
            long organizationId,
            List<ParticipantPreferences> preferences
    ) {
        List<Long> ids = ranked(organizationId, preferences)
                .movies()
                .stream()
                .map(Ranked::movieId)
                .toList();

        if (ids.isEmpty()) {
            return List.of();
        }

        List<Movie> movies = entityManager.createQuery(
                        """
                        SELECT DISTINCT m
                        FROM Movie m
                        LEFT JOIN FETCH m.genres
                        WHERE m.id IN :ids
                        """,
                        Movie.class
                )
                .setParameter("ids", ids)
                .getResultList();

        Map<Long, Movie> byId = new HashMap<>();

        for (Movie movie : movies) {
            byId.put(movie.getId(), movie);
        }

        return ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .toList();
    }

    @Transactional(readOnly = true)
    public Explanation explain(long organizationId, List<ParticipantPreferences> preferences) {
        RankedBundle result = ranked(organizationId, preferences);
        return new Explanation(organizationId, result.genrePoints(), result.moodPoints(),
                result.movies().stream().map(r -> new ExplainedMovie(
                        r.movieId(), r.title(), r.score(), r.duration())).toList());
    }

    private RankedBundle ranked(long organizationId, List<ParticipantPreferences> preferences) {
        OrganizationSettings settings = settingsRepository.findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nerasti organizacijos rekomendavimo nustatymai"));
        int genrePoints = settings.getGenrePoints();
        int moodPoints = settings.getMoodPoints();

        // Dažniausiai brangiausia užklausos dalis – 1000 JPA Movie + žanrų įkėlimas
        // ir kiekvieno objekto refleksinis nuskaitymas. Tai darome tik pirmą kartą.
        List<CatalogMovie> catalog = catalog();
        Map<Long, MovieFeatures> featuresById = new HashMap<>();
        for (CatalogMovie item : catalog) {
            featuresById.put(item.id(), item.features());
        }
        List<Set<String>> effectiveGenres = new ArrayList<>();
        for (ParticipantPreferences preference : preferences) {
            Set<String> genres = new HashSet<>(rules.genresOf(preference));
            // Panasiu filmu pasirinkimas praplecia zanru interesus.
            if (preference.similarMovieIds() != null) {
                for (Long likedId : preference.similarMovieIds()) {
                    MovieFeatures likedMovie = featuresById.get(likedId);
                    if (likedMovie != null) genres.addAll(likedMovie.genres());
                }
            }
            effectiveGenres.add(genres);
        }

        List<Ranked> best = catalog.stream()
                .map(item -> {
                    MovieFeatures f = item.features();
                    int score = rules.scoreGroup(f, preferences, effectiveGenres,
                            genrePoints, moodPoints);
                    return score == Integer.MIN_VALUE ? null
                            : new Ranked(item.id(), item.title(), score, f.durationMinutes());
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(Ranked::score).reversed()
                        .thenComparingInt(Ranked::duration))
                .limit(3)
                .toList();
        return new RankedBundle(genrePoints, moodPoints, best);
    }

    private List<CatalogMovie> catalog() {
        List<CatalogMovie> result = cachedCatalog;
        if (result != null) return result;
        synchronized (this) {
            result = cachedCatalog;
            if (result == null) {
                List<Movie> movies;
                try {
                    movies = entityManager.createQuery(
                            "select distinct m from Movie m left join fetch m.genres", Movie.class)
                            .getResultList();
                } catch (IllegalArgumentException modelHasDifferentGenreField) {
                    movies = movieRepository.findAll();
                }
                List<CatalogMovie> loaded = new ArrayList<>(movies.size());
                for (Movie movie : movies) {
                    MovieFeatures features = adapter.features(movie);
                    loaded.add(new CatalogMovie(features.id(), movie.getTitle(), features));
                }
                result = List.copyOf(loaded);
                cachedCatalog = result;
            }
        }
        return result;
    }

    @Transactional
    public Movie rouletteForRoom(
            Authentication auth,
            String roomCode
    ) {
        rooms.lockRoom(auth, roomCode);

        rooms.requireParticipant(auth, roomCode);

        Long selectedMovieId =
                rooms.getSelectedMovieId(roomCode);

        if (selectedMovieId != null) {

            return entityManager.createQuery(
                            """
                            SELECT DISTINCT m
                            FROM Movie m
                            LEFT JOIN FETCH m.genres
                            WHERE m.id = :id
                            """,
                            Movie.class
                    )
                    .setParameter("id", selectedMovieId)
                    .getResultList()
                    .stream()
                    .findFirst()
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Išrinktas filmas nerastas"
                            )
                    );
        }

        List<Movie> recommended = forRoom(auth, roomCode);

        Movie selectedMovie = roulette(recommended);

        rooms.setSelectedMovie(
                roomCode,
                selectedMovie.getId()
        );

        return selectedMovie;
    }

}
