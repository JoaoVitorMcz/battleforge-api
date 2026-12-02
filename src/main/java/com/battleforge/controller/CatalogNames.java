package com.battleforge.controller;

/** Input rules shared by the catalog endpoints. */
final class CatalogNames {

    /**
     * PokeAPI slugs such as "mr-mime" or "porygon2". Purely numeric values are rejected:
     * PokeAPI would accept an id, but the cache is keyed by name and would miss every time.
     */
    static final String SLUG = "^(?i)(?!\\d+$)[a-z0-9]+(-[a-z0-9]+)*$";

    static final String SLUG_MESSAGE = "must be a PokeAPI name such as 'mr-mime', not an id";

    private CatalogNames() {
    }
}
