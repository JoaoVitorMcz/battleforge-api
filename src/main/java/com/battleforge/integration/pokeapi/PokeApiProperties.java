package com.battleforge.integration.pokeapi;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Overridable so tests can point the client at WireMock. */
@ConfigurationProperties(prefix = "battleforge.pokeapi")
public record PokeApiProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
