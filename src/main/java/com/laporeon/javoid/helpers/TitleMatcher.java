package com.laporeon.javoid.helpers;

import com.laporeon.javoid.clients.TmdbClient.Title;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class TitleMatcher {

    private TitleMatcher() {
    }

    public static Set<String> words(String text) {
        return new HashSet<>(Arrays.asList(normalize(text).split(" ")));
    }

    public static boolean matchesAll(Title title, Set<String> queryWords) {
        return score(title, queryWords) >= queryWords.size();
    }

    public static Optional<Title> pickBest(List<Title> candidates, String query) {
        String normalizedQuery = normalize(query);
        Set<String> queryWords = words(query);
        return candidates.stream()
                         .filter(t -> normalize(t.title()).equals(normalizedQuery)
                                 || normalize(t.originalTitle()).equals(normalizedQuery))
                         .findFirst()
                         .or(() -> candidates.stream()
                                             .max(Comparator.comparingInt(t -> score(t, queryWords))));
    }

    private static int score(Title title, Set<String> queryWords) {
        return Stream.of(title.title(), title.originalTitle())
                     .mapToInt(name -> {
                         Set<String> titleWords = words(name);
                         return (int) queryWords.stream().filter(titleWords::contains).count();
                     })
                     .max()
                     .orElse(0);
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                         .replaceAll("\\p{M}", "")
                         .toLowerCase()
                         .replaceAll("[^\\p{L}\\p{N}]+", " ")
                         .trim();
    }
}
