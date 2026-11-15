package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.model.Genre;
import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;
import com.ugne.movieroulette.room.RoomService;
import com.ugne.movieroulette.service.MovieService;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class RecommendationServiceTest {

    @Test
    public void testIndividualRecommendation() {

        RoomService roomService = mock(RoomService.class);
        MovieService movieService = mock(MovieService.class);

        RecommendationService recommendationService =
                new RecommendationService(roomService, movieService);

        Genre comedy = mock(Genre.class);
        when(comedy.getName()).thenReturn("Komedija");

        Movie movieA = mock(Movie.class);

        when(movieA.getId()).thenReturn(1L);
        when(movieA.getDurationMinutes()).thenReturn(100);
        when(movieA.getMood()).thenReturn("Linksma");
        when(movieA.getGenres()).thenReturn(Set.of(comedy));

        Movie movieB = mock(Movie.class);

        when(movieB.getId()).thenReturn(2L);
        when(movieB.getDurationMinutes()).thenReturn(110);
        when(movieB.getMood()).thenReturn("Įtempta");
        when(movieB.getGenres()).thenReturn(Set.of(comedy));

        when(movieService.getAllMovies())
                .thenReturn(List.of(movieA, movieB));

        RoomDtos.PreferencesRequest preferences =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        120,
                        List.of()
                );

        List<Movie> results =
                recommendationService.getTopRecommendedMovies(preferences);

        assertEquals(2, results.size());
        assertSame(movieA, results.get(0));
        assertSame(movieB, results.get(1));
    }

    @Test
    public void testGroupConflictRecommendation() {

        RoomService roomService = mock(RoomService.class);
        MovieService movieService = mock(MovieService.class);

        RecommendationService recommendationService =
                new RecommendationService(roomService, movieService);

        Genre comedy = mock(Genre.class);
        Genre action = mock(Genre.class);

        when(comedy.getName()).thenReturn("Komedija");
        when(action.getName()).thenReturn("Veiksmo");

        Movie movieA = mock(Movie.class);

        when(movieA.getId()).thenReturn(1L);
        when(movieA.getDurationMinutes()).thenReturn(100);
        when(movieA.getMood()).thenReturn("Linksma");
        when(movieA.getGenres()).thenReturn(Set.of(comedy));

        Movie movieB = mock(Movie.class);

        when(movieB.getId()).thenReturn(2L);
        when(movieB.getDurationMinutes()).thenReturn(110);
        when(movieB.getMood()).thenReturn("Įtempta");
        when(movieB.getGenres()).thenReturn(Set.of(action));

        Movie movieC = mock(Movie.class);

        when(movieC.getId()).thenReturn(3L);
        when(movieC.getDurationMinutes()).thenReturn(120);
        when(movieC.getMood()).thenReturn("Linksma");
        when(movieC.getGenres()).thenReturn(Set.of(comedy, action));

        RoomDtos.PreferencesRequest participant1 =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        120,
                        List.of()
                );

        RoomDtos.PreferencesRequest participant2 =
                new RoomDtos.PreferencesRequest(
                        List.of("Veiksmo"),
                        "Įtempta",
                        120,
                        List.of()
                );

        RoomDtos.PreferencesRequest participant3 =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        120,
                        List.of()
                );

        when(movieService.getAllMovies())
                .thenReturn(List.of(movieA, movieB, movieC));

        when(roomService.getAllPreferences("KFDRA"))
                .thenReturn(List.of(participant1, participant2, participant3));

        List<Movie> results =
                recommendationService.getTopRecommendedMovies("KFDRA");

        assertEquals(3, results.size());
        assertSame(movieC, results.get(0));
        assertSame(movieA, results.get(1));
        assertSame(movieB, results.get(2));
        assertEquals(120, results.get(0).getDurationMinutes());
    }

    @Test
    public void testNoMoviesMatchDuration() {

        RoomService roomService = mock(RoomService.class);
        MovieService movieService = mock(MovieService.class);

        RecommendationService recommendationService =
                new RecommendationService(roomService, movieService);

        Movie movieA = mock(Movie.class);

        when(movieA.getId()).thenReturn(1L);
        when(movieA.getDurationMinutes()).thenReturn(90);

        Movie movieB = mock(Movie.class);

        when(movieB.getId()).thenReturn(2L);
        when(movieB.getDurationMinutes()).thenReturn(120);

        RoomDtos.PreferencesRequest participant1 =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        60,
                        List.of()
                );

        RoomDtos.PreferencesRequest participant2 =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        90,
                        List.of()
                );

        RoomDtos.PreferencesRequest participant3 =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija"),
                        "Linksma",
                        120,
                        List.of()
                );

        when(movieService.getAllMovies())
                .thenReturn(List.of(movieA, movieB));

        when(roomService.getAllPreferences("KFDRA"))
                .thenReturn(List.of(participant1, participant2, participant3));

        List<Movie> results =
                recommendationService.getTopRecommendedMovies("KFDRA");

        assertTrue(results.isEmpty());
    }


}
