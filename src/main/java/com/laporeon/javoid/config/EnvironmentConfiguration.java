package com.laporeon.javoid.config;

import com.laporeon.javoid.exceptions.ConfigurationException;
import io.github.cdimascio.dotenv.Dotenv;
import java.util.Optional;

public class EnvironmentConfiguration {
    private static final Dotenv ENV = Dotenv.configure().ignoreIfMissing().load();

    public static String token() {
        return require("DISCORD_TOKEN");
    }

    public static String welcomeChannelId() {
        return require("WELCOME_CHANNEL_ID");
    }

    public static Optional<String> rulesChannelId() {
        return get("RULES_CHANNEL_ID");
    }

    public static Optional<String> introductionChannelId() {
        return get("INTRODUCTION_CHANNEL_ID");
    }

    public static Optional<String> geminiApiKey() {
        return get("GEMINI_API_KEY");
    }

    public static String geminiModel() {
        return get("GEMINI_MODEL").orElse("gemini-3.5-flash-lite");
    }

    public static Optional<String> tmdbApiKey() {
        return get("TMDB_API_KEY");
    }

    public static void validate() {
        token();
        welcomeChannelId();
    }

    private static String require(String key) {
        return get(key).filter(value -> !value.isBlank())
                .orElseThrow(() -> new ConfigurationException(
                        "Required environment variable '%s' is missing or blank.".formatted(key)));
    }

    private static Optional<String> get(String key) {
        return Optional.ofNullable(System.getenv(key))
                .filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(ENV.get(key)))
                .filter(value -> !value.isBlank());
    }
}
