package com.battleforge.service;

import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.PokemonIndexEntry;
import com.battleforge.integration.pokeapi.PokeApiClient;
import com.battleforge.repository.PokemonIndexRepository;
import com.battleforge.repository.PokemonRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class PokemonCatalogService {

    private static final Logger log = LoggerFactory.getLogger(PokemonCatalogService.class);

    private final PokemonRepository pokemonRepository;
    private final PokemonIndexRepository indexRepository;
    private final PokeApiClient pokeApiClient;

    public PokemonCatalogService(PokemonRepository pokemonRepository, PokemonIndexRepository indexRepository,
                                 PokeApiClient pokeApiClient) {
        this.pokemonRepository = pokemonRepository;
        this.indexRepository = indexRepository;
        this.pokeApiClient = pokeApiClient;
    }

    public Pokemon findByName(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return CatalogCache.readThrough(
                () -> pokemonRepository.findByName(key),
                () -> {
                    log.info("Pokemon {} not cached, fetching from PokeAPI", key);
                    return pokeApiClient.fetchPokemon(key);
                },
                pokemonRepository::saveAndFlush);
    }

    public Page<PokemonIndexEntry> search(String search, Pageable pageable) {
        ensureIndexLoaded();
        return search == null || search.isBlank()
                ? indexRepository.findAll(pageable)
                : indexRepository.findByNameContainingIgnoreCase(search.strip(), pageable);
    }

    // ponytail: the name list is loaded once and never refreshed; truncate pokemon_index to pick up a new generation.
    private void ensureIndexLoaded() {
        if (indexRepository.count() > 0) {
            return;
        }
        log.info("Pokemon index empty, loading it from PokeAPI");
        try {
            indexRepository.saveAll(pokeApiClient.fetchPokemonIndex());
        } catch (DataIntegrityViolationException concurrentLoad) {
            log.debug("Pokemon index loaded concurrently by another request");
        }
    }
}
