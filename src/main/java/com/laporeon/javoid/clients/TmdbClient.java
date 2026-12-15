package com.laporeon.javoid.clients;

import com.laporeon.javoid.config.EnvironmentConfiguration;
import com.laporeon.javoid.exceptions.TmdbException;
import com.laporeon.javoid.helpers.TitleMatcher;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class TmdbClient {
    private static final Logger log = LoggerFactory.getLogger(TmdbClient.class);
    private static final String SEARCH_ENDPOINT = "https://api.themoviedb.org/3/search/multi?api_key=%s&language=pt-BR&include_adult=false&query=%s";
    private static final int MAX_QUERY_VARIANTS = 6;
    private static final String PROVIDERS_ENDPOINT = "https://api.themoviedb.org/3/%s/%d/watch/providers?api_key=%s";
    private static final String DETAILS_ENDPOINT = "https://api.themoviedb.org/3/%s/%d?api_key=%s";
    private static final String PAGE_URL = "https://www.themoviedb.org/%s/%d";
    private static final String PROVIDERS_COUNTRY = "BR";
    private static final String IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500";
    private static final HttpClient HTTP = HttpClient.newBuilder()
                                                     .connectTimeout(Duration.ofSeconds(10))
                                                     .build();

    public record Title(long id, boolean series, String title, String originalTitle, String overview, String releaseDate, String posterUrl,
                        String url, List<String> providers, int runtimeMinutes, int episodeCount,
                        String status) {
        Title withDetails(List<String> providers, Details details) {
            return new Title(id, series, title, originalTitle, overview, releaseDate, posterUrl, url, providers,
                    series ? 0 : details.size(), series ? details.size() : 0, details.status());
        }
    }

    private record Details(int size, String status) {
        static final Details UNKNOWN = new Details(0, null);
    }

    private TmdbClient() {
    }

    public static CompletableFuture<Optional<Title>> search(String query) {
        String apiKey = EnvironmentConfiguration.tmdbApiKey().orElse(null);
        if (apiKey == null) {
            log.error("TMDB_API_KEY is not set or is blank: /filmes command will not work until it is configured.");
            return CompletableFuture.failedFuture(new TmdbException("TMDB_API_KEY is not configured"));
        }

        return searchCandidates(apiKey, queryVariants(query), 0, TitleMatcher.words(query), List.of())
                .thenApply(candidates -> TitleMatcher.pickBest(candidates, query))
                .thenCompose(result -> result.map(
                                                     title -> fetchProviders(title, apiKey).thenCombine(fetchDetails(title, apiKey),
                                                             (providers, details) -> Optional.of(title.withDetails(providers, details))))
                                             .orElseGet(() -> CompletableFuture.completedFuture(result)));
    }

    private static CompletableFuture<List<Title>> searchCandidates(String apiKey, List<String> queries, int index,
                                                                   Set<String> queryWords, List<Title> found) {
        if (index >= queries.size()) return CompletableFuture.completedFuture(found);

        String query = queries.get(index);
        return send(SEARCH_ENDPOINT.formatted(
                URLEncoder.encode(apiKey, StandardCharsets.UTF_8),
                URLEncoder.encode(query, StandardCharsets.UTF_8)))
                .thenApply(response -> parse(response, query))
                .thenCompose(candidates -> {
                    List<Title> merged = new ArrayList<>(found);
                    merged.addAll(candidates);
                    boolean complete = merged.stream().anyMatch(t -> TitleMatcher.matchesAll(t, queryWords));
                    return complete
                            ? CompletableFuture.completedFuture(merged)
                            : searchCandidates(apiKey, queries, index + 1, queryWords, merged);
                });
    }

    private static List<String> queryVariants(String query) {
        String[] words = query.split("\\s+");
        List<String> variants = new ArrayList<>();
        variants.add(query);
        for (int i = 1; i < words.length; i++) {
            variants.add(String.join(" ", Arrays.copyOfRange(words, 0, i)) + ": "
                    + String.join(" ", Arrays.copyOfRange(words, i, words.length)));
        }
        return variants.stream().limit(MAX_QUERY_VARIANTS).toList();
    }

    private static CompletableFuture<HttpResponse<String>> send(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                                         .timeout(Duration.ofSeconds(15))
                                         .header("Accept", "application/json")
                                         .GET()
                                         .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    private static CompletableFuture<Details> fetchDetails(Title title, String apiKey) {
        String url = DETAILS_ENDPOINT.formatted(title.series() ? "tv" : "movie", title.id(),
                URLEncoder.encode(apiKey, StandardCharsets.UTF_8));
        return send(url)
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        log.warn("TMDB details returned HTTP {} | id={}", response.statusCode(), title.id());
                        return Details.UNKNOWN;
                    }
                    DataObject json = DataObject.fromJson(response.body());
                    return new Details(json.getInt(title.series() ? "number_of_episodes" : "runtime", 0),
                            json.getString("status", null));
                })
                .exceptionally(failure -> {
                    log.warn("Failed to fetch TMDB details | id={}", title.id(), failure);
                    return Details.UNKNOWN;
                });
    }

    private static CompletableFuture<List<String>> fetchProviders(Title title, String apiKey) {
        String url = PROVIDERS_ENDPOINT.formatted(title.series() ? "tv" : "movie", title.id(),
                URLEncoder.encode(apiKey, StandardCharsets.UTF_8));

        return send(url)
                .thenApply(response -> parseProviders(response, title))
                .exceptionally(failure -> {
                    log.warn("Failed to fetch TMDB watch providers | id={}", title.id(), failure);
                    return List.of();
                });
    }

    private static List<String> parseProviders(HttpResponse<String> response, Title title) {
        if (response.statusCode() != 200) {
            log.warn("TMDB watch providers returned HTTP {} | id={}", response.statusCode(), title.id());
            return List.of();
        }

        DataObject country = DataObject.fromJson(response.body())
                                       .optObject("results")
                                       .flatMap(results -> results.optObject(PROVIDERS_COUNTRY))
                                       .orElse(null);
        if (country == null) return List.of();

        DataArray flatrate = country.optArray("flatrate").orElse(null);
        if (flatrate == null) return List.of();

        List<String> names = new ArrayList<>();
        for (int i = 0; i < flatrate.length(); i++) {
            String name = flatrate.getObject(i).getString("provider_name", "");
            if (!name.isBlank()) names.add(name);
        }
        return names;
    }

    private static List<Title> parse(HttpResponse<String> response, String query) {
        if (response.statusCode() != 200) {
            log.error("TMDB API returned HTTP {} | query={} | body={}", response.statusCode(), query, response.body());
            throw new TmdbException("TMDB API returned HTTP " + response.statusCode());
        }

        DataArray results = DataObject.fromJson(response.body()).getArray("results");
        List<Title> titles = new ArrayList<>();
        for (int i = 0; i < results.length(); i++) {
            DataObject item = results.getObject(i);
            String type = item.getString("media_type", "");
            boolean isMovie = type.equals("movie");
            if (!isMovie && !type.equals("tv")) continue;

            long id = item.getLong("id");
            String posterPath = item.getString("poster_path", null);
            titles.add(new Title(
                    id,
                    !isMovie,
                    item.getString(isMovie ? "title" : "name", ""),
                    item.getString(isMovie ? "original_title" : "original_name", ""),
                    item.getString("overview", ""),
                    item.getString(isMovie ? "release_date" : "first_air_date", null),
                    posterPath == null || posterPath.isBlank() ? null : IMAGE_BASE_URL + posterPath,
                    PAGE_URL.formatted(isMovie ? "movie" : "tv", id),
                    List.of(),
                    0,
                    0,
                    null));
        }
        return titles;
    }
}
