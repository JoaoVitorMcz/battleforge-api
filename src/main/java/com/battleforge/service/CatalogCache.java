package com.battleforge.service;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;

/** Read-through cache over the database: serve the stored row, else fetch once and store it. */
final class CatalogCache {

    private CatalogCache() {
    }

    // No surrounding transaction on purpose: the PokeAPI call must not hold a database connection.
    static <T> T readThrough(Supplier<Optional<T>> stored, Supplier<T> fetch, Function<T, T> save) {
        return stored.get().orElseGet(() -> {
            T fetched = fetch.get();
            try {
                return save.apply(fetched);
            } catch (DataIntegrityViolationException concurrentInsert) {
                // ponytail: two first requests for the same entry race; the loser re-reads the winner's row.
                return stored.get().orElseThrow(() -> concurrentInsert);
            }
        });
    }
}
