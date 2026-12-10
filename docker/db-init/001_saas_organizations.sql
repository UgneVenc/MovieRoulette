-- MovieRoulette III etapas: organizaciju ir paskyru duomenu modelis
-- Saugus paleidimas: NEISTRINA esamu movies, genres ar movie_genres lenteliu.
-- Vykdyti MySQL Workbench, prijungus prie savo MySQL serverio.

CREATE DATABASE IF NOT EXISTS movieroulette
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE movieroulette;

-- SaaS klientas (organizacija).
CREATE TABLE IF NOT EXISTS organizations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_organizations_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Prisijungimo paskyra. Saugomas slaptazodzio HASH, o ne tikras slaptazodis.
CREATE TABLE IF NOT EXISTS app_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_users_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Vienas naudotojas gali priklausyti vienai ar kelioms organizacijoms.
-- Role nustatoma kiekvienai organizacijai atskirai.
CREATE TABLE IF NOT EXISTS organization_memberships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_org_membership UNIQUE (organization_id, user_id),
    INDEX idx_org_membership_user (user_id),
    CONSTRAINT fk_membership_organization FOREIGN KEY (organization_id)
        REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_membership_user FOREIGN KEY (user_id)
        REFERENCES app_users(id) ON DELETE CASCADE,
    CONSTRAINT chk_org_role CHECK (role IN ('ADMIN', 'MEMBER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Kiekviena organizacija turi SAVUS rekomendavimo parametrus.
CREATE TABLE IF NOT EXISTS organization_settings (
    organization_id BIGINT NOT NULL,
    genre_points INT NOT NULL DEFAULT 2,
    mood_points INT NOT NULL DEFAULT 3,
    PRIMARY KEY (organization_id),
    CONSTRAINT fk_settings_organization FOREIGN KEY (organization_id)
        REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT chk_genre_points CHECK (genre_points >= 0),
    CONSTRAINT chk_mood_points CHECK (mood_points >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Tikrinimas: turetu rodyti 4 naujas lenteles.
SHOW TABLES LIKE 'org%';
SHOW TABLES LIKE 'app_users';

-- Pasirinktinai galima sukurti dvi TESTINES organizacijas:
-- INSERT IGNORE INTO organizations (name)
-- VALUES ('Organizacija A'), ('Organizacija B');
-- INSERT INTO organization_settings (organization_id)
-- SELECT o.id FROM organizations o
-- LEFT JOIN organization_settings s ON s.organization_id = o.id
-- WHERE s.organization_id IS NULL;
-- SELECT o.id, o.name, s.genre_points, s.mood_points
-- FROM organizations o LEFT JOIN organization_settings s ON s.organization_id = o.id;

-- BOOTSTRAP Docker: tuscioje duomenu bazeje privalomos dvi demo organizacijos.
-- DemoUsersSeeder su aktyviu 'dev' profiliu iesko butent siu pavadinimu.
-- INSERT IGNORE leidzia saugiai paleisti pakartotinai nekeiciant esamu irasu.
INSERT IGNORE INTO organizations (name)
VALUES ('Organizacija A'), ('Organizacija B');

INSERT IGNORE INTO organization_settings (organization_id, genre_points, mood_points)
SELECT id, 2, 3
FROM organizations
WHERE name IN ('Organizacija A', 'Organizacija B');
