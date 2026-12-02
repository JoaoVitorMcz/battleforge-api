package com.battleforge.service;

import com.battleforge.domain.model.Move;
import com.battleforge.integration.pokeapi.PokeApiClient;
import com.battleforge.repository.MoveRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MoveCatalogService {

    private static final Logger log = LoggerFactory.getLogger(MoveCatalogService.class);

    private final MoveRepository moveRepository;
    private final PokeApiClient pokeApiClient;

    public MoveCatalogService(MoveRepository moveRepository, PokeApiClient pokeApiClient) {
        this.moveRepository = moveRepository;
        this.pokeApiClient = pokeApiClient;
    }

    public Move findByName(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return CatalogCache.readThrough(
                () -> moveRepository.findByName(key),
                () -> {
                    log.info("Move {} not cached, fetching from PokeAPI", key);
                    return pokeApiClient.fetchMove(key);
                },
                moveRepository::saveAndFlush);
    }
}
