USE movieroulette;

ALTER TABLE saas_rooms
    ADD COLUMN selected_movie_id BIGINT NULL,
    ADD CONSTRAINT fk_saas_rooms_selected_movie
        FOREIGN KEY (selected_movie_id)
        REFERENCES movies(id)
        ON DELETE SET NULL;