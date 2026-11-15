package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.model.Genre;
import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;
import com.ugne.movieroulette.room.RoomService;
import com.ugne.movieroulette.service.MovieService;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RecommendationService {

    private static final int RECOMENDED_MOVIE_COUNT = 3;

    private final RoomService roomService;
    private final MovieService movieService;

    public RecommendationService(
            RoomService roomService,
            MovieService movieService
    ) {
        this.roomService = roomService;
        this.movieService = movieService;
    }


    public List<Movie> FilterMovies(List<RoomDtos.PreferencesRequest> preferences) {

        List<Movie> recommendedMovies = new ArrayList<>();

        int movieMaxDuration = preferences.stream()
                .mapToInt(p -> p.maxDuration())
                .min()
                .orElseThrow();

        List<Movie> movies = movieService.getAllMovies();

        for (Movie movie : movies) {

            boolean alreadyWatched = preferences.stream()
                    .anyMatch(p ->
                            p.similarMovieIds().contains(movie.getId())
                    );

            if (alreadyWatched) {
                continue;
            }

            if (movie.getDurationMinutes() <= movieMaxDuration) {


                for (RoomDtos.PreferencesRequest p : preferences) {

                    boolean moodMatches = movie.getMood().equalsIgnoreCase(p.mood());

                    boolean genreMatches = movie.getGenres().stream()
                            .anyMatch(genre -> p.genres().contains(genre.getName()));

                    if (moodMatches || genreMatches) {
                        recommendedMovies.add(movie);
                        break;
                    }
                }
            }
        }

        System.out.println("Filmu kataloge: " + movies.size());
        System.out.println("Po filtravimo: " + recommendedMovies.size());

        return recommendedMovies;
    }

    public List<Movie> CountRecomendationPoints(List<RoomDtos.PreferencesRequest> preferences) {

        List<Movie> recommendedMovies = FilterMovies(preferences);
        Map<Long, Integer> moviePoints = new HashMap<>();


        for (Movie movie : recommendedMovies) {

            int groupScore = Integer.MAX_VALUE;

            for (RoomDtos.PreferencesRequest p : preferences) {

                int participantScore = 0;

                for (Genre genre : movie.getGenres()) {

                    if (p.genres().contains(genre.getName())) {
                        participantScore += 2;
                    }
                }

                if (movie.getMood().equalsIgnoreCase(p.mood())) {
                    participantScore += 3;
                }

                groupScore = Math.min(groupScore, participantScore);
            }

            moviePoints.put(movie.getId(), groupScore);
        }

        recommendedMovies.sort(
                Comparator
                        .comparingInt((Movie movie) -> moviePoints.get(movie.getId()))
                        .reversed()
                        .thenComparingInt(Movie::getDurationMinutes));

        return recommendedMovies;
    }

    public List<Movie> getTopRecommendedMovies(RoomDtos.PreferencesRequest preferences) {

        List<Movie> recommendedMovies = CountRecomendationPoints(List.of(preferences));
        int count = Math.min(RECOMENDED_MOVIE_COUNT, recommendedMovies.size());

        return recommendedMovies.subList(0, count);
    }


    public List<Movie> getTopRecommendedMovies(String roomCode) {

        List<Movie> recommendedMovies = CountRecomendationPoints(roomService.getAllPreferences(roomCode));
        int count = Math.min(RECOMENDED_MOVIE_COUNT, recommendedMovies.size());

        return recommendedMovies.subList(0, count);
    }

    public Movie getRandomMovie(RoomDtos.PreferencesRequest preferences){

        List<Movie> RandomList = getTopRecommendedMovies(preferences);

        if (RandomList.isEmpty()) {
            return null;
        }

        int randomNum = (int)(Math.random() * (RECOMENDED_MOVIE_COUNT-1));

        return RandomList.get(randomNum);
    }

    public Movie getRandomMovie(String roomCode){

        List<Movie> RandomList = getTopRecommendedMovies(roomCode);

        if (RandomList.isEmpty()) {
            return null;
        }

        Random random = new Random(roomCode.hashCode());
        int randomNum = random.nextInt(RandomList.size());

        return RandomList.get(randomNum);
    }
}
