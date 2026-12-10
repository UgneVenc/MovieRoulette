package com.ugne.movieroulette.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.ugne.movieroulette.model.Movie;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.net.URLEncoder;
import java.util.List;
import java.util.Base64;
import com.ugne.movieroulette.room.RoomDtos;


public class MovieApiClient {

    private static final String BASE_URL = System.getenv().getOrDefault("MOVIE_API_BASE_URL", "http://localhost:8080");

    private final HttpClient client = HttpClient.newHttpClient();


    // Visoms API uzklausoms naudojama ta pati HTTP Basic antraste.
    private final String authorizationHeader;

    // Paliekamas senas konstruktorius testams ir esamiems klases iskvietimams.
    // Testams kredencialus galima perduoti aplinkos kintamaisiais.
    public MovieApiClient() {
        this(System.getenv("MOVIE_CLIENT_USERNAME"),
                System.getenv("MOVIE_CLIENT_PASSWORD"));
    }

    public MovieApiClient(String username, String password) {
        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            this.authorizationHeader = null;
        } else {
            String credentials = username + ":" + password;
            this.authorizationHeader = "Basic " + Base64.getEncoder()
                    .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        }
    }

    private HttpRequest.Builder authorizedBuilder() {
        HttpRequest.Builder builder = HttpRequest.newBuilder();
        if (authorizationHeader != null) {
            builder.header("Authorization", authorizationHeader);
        }
        return builder;
    }

    public boolean authenticate() {
        try {
            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/auth/me"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() == 200) {
                return true;
            }
            if (response.statusCode() == 401) {
                System.out.println("Neteisingas prisijungimo vardas arba slaptazodis.");
            } else {
                System.out.println("Prisijungimo klaida. HTTP: " + response.statusCode());
            }
            return false;
        } catch (Exception e) {
            System.out.println("Nepavyko susisiekti su serveriu: " + e.getMessage());
            return false;
        }
    }

    private final JsonMapper roomMapper =
            JsonMapper.builder().build();

    public RoomDtos.JoinResponse createRoom() {
        return sendRoomRequest("/api/v2/rooms", "POST", RoomDtos.JoinResponse.class);
    }

    public RoomDtos.JoinResponse joinRoom(String code) {
        return sendRoomRequest("/api/v2/rooms/" + code + "/join", "POST", RoomDtos.JoinResponse.class);
    }

    public RoomDtos.RoomView getRoom(String code) {
        return sendRoomRequest("/api/v2/rooms/" + code, "GET", RoomDtos.RoomView.class);
    }

    public RoomDtos.RoomView updateReady(String code, String participantId, boolean ready) {
        String path = "/api/v2/rooms/" + code
                + "/participants/" + participantId
                + "/ready?ready=" + ready;

        return sendRoomRequest(path, "PUT", RoomDtos.RoomView.class);
    }

    private <T> T sendRoomRequest(String path, String method, Class<T> responseType) {
        try {
            HttpRequest.Builder builder = authorizedBuilder()
                    .uri(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(5));

            HttpRequest request = switch (method) {
                case "GET" -> builder.GET().build();
                case "POST" -> builder.POST(HttpRequest.BodyPublishers.noBody()).build();
                case "PUT" -> builder.PUT(HttpRequest.BodyPublishers.noBody()).build();
                default -> throw new IllegalArgumentException(
                        "Nepalaikomas HTTP metodas"
                );
            };

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8
                    )
            );

            if (response.statusCode() != 200) {
                System.out.println(
                        "Kambario uzklausos klaida. HTTP: "
                                + response.statusCode()
                );
                return null;
            }

            return roomMapper.readValue(
                    response.body(),
                    responseType
            );

        } catch (Exception e) {
            System.out.println(
                    "Nepavyko susisiekti su kambario serveriu: "
                            + e.getMessage()
            );
            return null;
        }
    }


    public record MoviePage(String content, int totalPages) {
    }

    public boolean isServerRunning() {

        try {
            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/status"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            return response.statusCode() == 200;

        } catch (Exception e) {
            return false;
        }
    }

    public MoviePage getMovies(int page) {

        try {
            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/movies?page=" + page))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() != 200) {
                System.out.println("Nepavyko gauti filmu. HTTP: " + response.statusCode());
                return null;
            }

            int totalPages = Integer.parseInt(
                    response.headers()
                            .firstValue("X-Total-Pages")
                            .orElse("1")
            );

            return new MoviePage(
                    response.body(),
                    totalPages
            );

        } catch (Exception e) {
            System.out.println("Nepavyko susisiekti su serveriu.");
            return null;
        }
    }

    public List<Movie> searchMovies(String title) {

        try {
            String encodedTitle = URLEncoder.encode(title, StandardCharsets.UTF_8);

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/movies/search?title=" + encodedTitle))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() != 200) {
                System.out.println("Filmu paieskos klaida: " + response.statusCode());
                return null;
            }

            JsonMapper mapper = JsonMapper.builder().build();

            return mapper.readValue(
                    response.body(),
                    new TypeReference<List<Movie>>() {}
            );

        } catch (Exception e) {
            System.out.println("Nepavyko gauti filmu: " + e.getMessage());
            return null;
        }
    }

    public boolean leaveRoom(String code, String participantId) {

        try {

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(
                            BASE_URL + "/api/v2/rooms/" + code
                                    + "/participants/" + participantId
                    ))
                    .timeout(Duration.ofSeconds(5))
                    .DELETE()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200 ||
                    response.statusCode() == 204) {
                return true;
            }

            System.out.println(
                    "Nepavyko iseiti is kambario. HTTP: "
                            + response.statusCode()
            );

            return false;

        } catch (Exception e) {

            System.out.println(
                    "Rysio klaida: " + e.getMessage()
            );

            return false;
        }
    }

    public RoomDtos.RoomView saveRoomPreferences(
            String code,
            String participantId,
            RoomDtos.PreferencesRequest preferences
    ) {

        try {

            JsonMapper mapper = JsonMapper.builder().build();

            String json = mapper.writeValueAsString(preferences);

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(
                            BASE_URL + "/api/v2/rooms/" + code
                                    + "/participants/" + participantId
                                    + "/preferences"
                    ))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            json,
                            StandardCharsets.UTF_8
                    ))
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8
                    )
            );

            if (response.statusCode() != 200) {

                System.out.println(
                        "Nepavyko issaugoti pageidavimu. HTTP: "
                                + response.statusCode()
                );

                return null;
            }

            return mapper.readValue(
                    response.body(),
                    RoomDtos.RoomView.class
            );

        } catch (Exception e) {

            System.out.println(
                    "Nepavyko issaugoti pageidavimu: "
                            + e.getMessage()
            );

            return null;
        }
    }

    public List<Movie> getRoomRecommendations(String roomCode) {

        try {

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/v2/rooms/"
                                    + roomCode
                                    + "/recommendations"))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                System.out.println("Nepavyko gauti rekomendaciju. HTTP: " + response.statusCode());
                return null;
            }

            JsonMapper mapper = JsonMapper.builder().build();

            return mapper.readValue(response.body(), new TypeReference<List<Movie>>() {});

        } catch (Exception e) {
            System.out.println(
                    "Rekomendaciju klaida: " + e.getMessage()
            );
            return null;
        }
    }


    public List<Movie> getIndividualRecommendations(RoomDtos.PreferencesRequest preferences) {

        try {
            JsonMapper mapper = JsonMapper.builder().build();

            String json = mapper.writeValueAsString(preferences);

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/v2/recommendations/individual"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() != 200) {
                System.out.println("Nepavyko gauti rekomendaciju. HTTP: " + response.statusCode());
                return null;
            }

            return mapper.readValue(
                    response.body(),
                    new TypeReference<List<Movie>>() {}
            );

        } catch (Exception e) {
            System.out.println("Rekomendaciju klaida: " + e.getMessage());
            return null;
        }
    }

    public Movie getRandomMovieIndividual(RoomDtos.PreferencesRequest preferences){
        try {
            JsonMapper mapper = JsonMapper.builder().build();

            String json = mapper.writeValueAsString(preferences);

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/v2/recommendations/individual/MovieRoulette"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() != 200) {
                System.out.println("Nepavyko gauti atsitiktinio filmo. HTTP: " + response.statusCode());
                return null;
            }

            return mapper.readValue(
                    response.body(),
                    new TypeReference<Movie>() {}
            );

        } catch (Exception e) {
            System.out.println("Rekomendaciju klaida: " + e.getMessage());
            return null;
        }

    }

    public Movie getRandomMovieGroup(String roomCode) {

        try {

            HttpRequest request = authorizedBuilder()
                    .uri(URI.create(BASE_URL + "/api/v2/rooms/"
                            + roomCode
                            + "/recommendations/MovieRoulette"))
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8
                    )
            );

            if (response.statusCode() != 200) {

                System.out.println(
                        "Nepavyko gauti rekomendacijų. HTTP: "
                                + response.statusCode()
                );

                return null;
            }

            JsonMapper mapper = JsonMapper.builder().build();

            return mapper.readValue(
                    response.body(),
                    new TypeReference<Movie>() {}
            );

        } catch (Exception e) {

            System.out.println(
                    "Klaida gaunant grupės filmą: "
                            + e.getMessage()
            );

            return null;
        }
    }

}
