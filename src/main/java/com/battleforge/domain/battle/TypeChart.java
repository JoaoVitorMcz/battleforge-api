package com.battleforge.domain.battle;

import com.battleforge.domain.model.Type;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Type effectiveness, Gen 6 onward: attacking type against one or two defending types. */
public final class TypeChart {

    public static final String DEFAULT_RESOURCE = "/data/type-chart.json";
    private static final Set<Double> VALID_MULTIPLIERS = Set.of(0.0, 0.5, 1.0, 2.0);

    private final double[][] multipliers = new double[Type.values().length][Type.values().length];

    /** Requires every one of the 18x18 pairs, so a gap in the data fails at startup, not mid-battle. */
    public TypeChart(Map<Type, Map<Type, Double>> chart) {
        for (Type attacking : Type.values()) {
            Map<Type, Double> row = chart.get(attacking);
            for (Type defending : Type.values()) {
                Double multiplier = row == null ? null : row.get(defending);
                if (multiplier == null || !VALID_MULTIPLIERS.contains(multiplier)) {
                    throw new IllegalArgumentException("Type chart has no valid multiplier for %s -> %s: %s"
                            .formatted(attacking, defending, multiplier));
                }
                multipliers[attacking.ordinal()][defending.ordinal()] = multiplier;
            }
        }
    }

    public static TypeChart loadDefault() {
        try (InputStream in = TypeChart.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Type chart resource missing: " + DEFAULT_RESOURCE);
            }
            ObjectMapper mapper = new ObjectMapper();
            JsonNode chart = mapper.readTree(in).get("chart");
            return new TypeChart(mapper.convertValue(chart, new TypeReference<Map<Type, Map<Type, Double>>>() { }));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + DEFAULT_RESOURCE, e);
        }
    }

    public double effectiveness(Type attacking, Type defending) {
        return multipliers[attacking.ordinal()][defending.ordinal()];
    }

    /** Product over the defender's types: 0, 0.25, 0.5, 1, 2 or 4. */
    public double effectiveness(Type attacking, List<Type> defending) {
        return defending.stream()
                .mapToDouble(type -> effectiveness(attacking, type))
                .reduce(1.0, (a, b) -> a * b);
    }
}
