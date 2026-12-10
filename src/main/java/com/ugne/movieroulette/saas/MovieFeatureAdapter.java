package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.Movie;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Plonas adapteris tarp Movie JPA modelio ir rekomendavimo taisykliu.
 * Lauku alternatyvos (getMood, getGenres, getDurationMinutes) paliktos del
 * skirtingu I/II etapu Movie realizaciju. Jei tavo Movie kitoks - koreguok tik cia.
 */
@Component
public class MovieFeatureAdapter {

    public MovieFeatures features(Movie movie) {
        Object durationValue = read(movie, "durationMinutes", "duration", "runtime");
        int duration = durationValue instanceof Number n ? n.intValue() : 0;
        Object movieIdValue = read(movie, "id");
        long id = movieIdValue instanceof Number n ? n.longValue() : -1;
        Object moodValue = read(movie, "mood", "moods");
        String mood = normalize(moodValue == null ? "" : moodValue.toString());
        Object genreValue = read(movie, "genres", "genre");
        Set<String> genres = new HashSet<>();
        if (genreValue instanceof Collection<?> values) {
            for (Object genre : values) {
                Object name = read(genre, "name", "genreName", "title");
                genres.add(normalize(name == null ? genre.toString() : name.toString()));
            }
        } else if (genreValue != null) {
            genres.add(normalize(genreValue.toString()));
        }
        return new MovieFeatures(id, duration, mood, Set.copyOf(genres));
    }

    private Object read(Object object, String... names) {
        if (object == null) return null;
        if (object instanceof String) return object;
        var wrapper = new BeanWrapperImpl(object);
        for (String name : names) {
            if (wrapper.isReadableProperty(name)) return wrapper.getPropertyValue(name);
        }
        return null;
    }

    public static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    public record MovieFeatures(long id, int durationMinutes, String mood, Set<String> genres) {}
}
