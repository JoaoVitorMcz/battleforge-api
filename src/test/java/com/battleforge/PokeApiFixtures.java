package com.battleforge;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Unedited PokeAPI responses stored under src/test/resources/pokeapi. */
public final class PokeApiFixtures {

    private PokeApiFixtures() {
    }

    public static String fixture(String name) {
        try (InputStream in = PokeApiFixtures.class.getResourceAsStream("/pokeapi/" + name)) {
            if (in == null) {
                throw new IllegalArgumentException("No PokeAPI fixture named " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
