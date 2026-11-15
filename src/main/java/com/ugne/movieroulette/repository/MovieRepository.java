package com.ugne.movieroulette.repository;

import com.ugne.movieroulette.model.Movie;
import jakarta.persistence.Enumerated;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    @Override
    @EntityGraph(attributePaths = {"genres"})
    List<Movie> findAll();

    @EntityGraph(attributePaths = {"genres"})
    List<Movie> findByTitleContainingIgnoreCase(String title);

}

