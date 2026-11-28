package com.battleforge.integration.pokeapi;

import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.PokemonIndexEntry;
import com.battleforge.exception.PokeApiUnavailableException;
import com.battleforge.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The only door to PokeAPI. Returns domain objects, never PokeAPI payloads, so the rest of
 * the application is unaware of the external schema.
 */
@Component
@EnableConfigurationProperties(PokeApiProperties.class)
public class PokeApiClient {

    // Above the ~1350 species and forms PokeAPI lists today, so one request gets them all.
    private static final int INDEX_LIMIT = 2000;

    private final RestClient restClient;

    public PokeApiClient(RestClient.Builder builder, PokeApiProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public Pokemon fetchPokemon(String name) {
        return PokeApiMapper.toPokemon(get("Pokemon", name, PokeApiDtos.PokemonDto.class, "/pokemon/{name}", name));
    }

    public Move fetchMove(String name) {
        return PokeApiMapper.toMove(get("Move", name, PokeApiDtos.MoveDto.class, "/move/{name}", name));
    }

    public List<PokemonIndexEntry> fetchPokemonIndex() {
        return PokeApiMapper.toIndex(get("Pokemon list", "all", PokeApiDtos.ResourceList.class,
                "/pokemon?limit={limit}", INDEX_LIMIT));
    }

    private <T> T get(String resource, String id, Class<T> type, String uri, Object... variables) {
        try {
            return restClient.get()
                    .uri(uri, variables)
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                        throw ResourceNotFoundException.of(resource, id);
                    })
                    .body(type);
        } catch (RestClientException e) {
            throw new PokeApiUnavailableException("PokeAPI request failed for %s %s".formatted(resource, id), e);
        }
    }
}
