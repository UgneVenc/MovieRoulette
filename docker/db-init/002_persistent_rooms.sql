-- MovieRoulette III etapas: DB kambariai su tenant ownership.
-- Tik prideda lenteles, jokiu senu duomenu netrina.
CREATE DATABASE IF NOT EXISTS movieroulette CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE movieroulette;

CREATE TABLE IF NOT EXISTS saas_rooms (
    code CHAR(5) NOT NULL,
    organization_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (code),
    KEY idx_saas_rooms_org (organization_id),
    CONSTRAINT fk_saas_rooms_org FOREIGN KEY (organization_id)
        REFERENCES organizations(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS saas_room_participants (
    id VARCHAR(36) NOT NULL,
    room_code CHAR(5) NOT NULL,
    user_id BIGINT NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    creator BOOLEAN NOT NULL DEFAULT FALSE,
    ready BOOLEAN NOT NULL DEFAULT FALSE,
    preferences_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    mood VARCHAR(120) NULL,
    max_duration INT NULL,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_saas_participants_room (room_code),
    KEY idx_saas_participants_user (user_id),
    CONSTRAINT fk_saas_participants_room FOREIGN KEY (room_code)
        REFERENCES saas_rooms(code) ON DELETE CASCADE,
    CONSTRAINT fk_saas_participants_user FOREIGN KEY (user_id)
        REFERENCES app_users(id) ON DELETE CASCADE,
    CONSTRAINT chk_saas_max_duration CHECK (max_duration IS NULL OR max_duration BETWEEN 1 AND 600)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS saas_room_genres (
    participant_id VARCHAR(36) NOT NULL,
    genre VARCHAR(80) NOT NULL,
    PRIMARY KEY (participant_id, genre),
    CONSTRAINT fk_saas_room_genres_participant FOREIGN KEY (participant_id)
        REFERENCES saas_room_participants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS saas_room_similar_movies (
    participant_id VARCHAR(36) NOT NULL,
    movie_id BIGINT NOT NULL,
    PRIMARY KEY (participant_id, movie_id),
    CONSTRAINT fk_saas_room_similar_movies_participant FOREIGN KEY (participant_id)
        REFERENCES saas_room_participants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
