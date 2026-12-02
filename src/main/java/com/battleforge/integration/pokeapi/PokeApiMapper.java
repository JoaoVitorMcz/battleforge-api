package com.battleforge.integration.pokeapi;

import com.battleforge.domain.model.BaseStats;
import com.battleforge.domain.model.DamageClass;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.PokemonIndexEntry;
import com.battleforge.domain.model.Stat;
import com.battleforge.domain.model.StatChange;
import com.battleforge.domain.model.Type;
import com.battleforge.exception.ResourceNotFoundException;
import com.battleforge.integration.pokeapi.PokeApiDtos.MoveDto;
import com.battleforge.integration.pokeapi.PokeApiDtos.MoveMeta;
import com.battleforge.integration.pokeapi.PokeApiDtos.NamedResource;
import com.battleforge.integration.pokeapi.PokeApiDtos.PokemonDto;
import com.battleforge.integration.pokeapi.PokeApiDtos.Sprites;
import com.battleforge.integration.pokeapi.PokeApiDtos.StatSlot;
import com.battleforge.integration.pokeapi.PokeApiDtos.TypeSlot;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Translates PokeAPI slugs ("special-attack", "fire") into the domain's enums and objects. */
final class PokeApiMapper {

    private static final String NO_AILMENT = "none";
    private static final String SPRITE_URL =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/%d.png";

    private PokeApiMapper() {
    }

    static Pokemon toPokemon(PokemonDto dto) {
        List<Type> types = dto.types().stream()
                .sorted(Comparator.comparingInt(TypeSlot::slot))
                .map(slot -> toType(slot.type().name(), "Pokemon", dto.name()))
                .toList();
        Map<Stat, Integer> stats = dto.stats().stream()
                .collect(Collectors.toMap(slot -> toStat(slot.stat().name()), StatSlot::baseStat));
        BaseStats baseStats = new BaseStats(stats.get(Stat.HP), stats.get(Stat.ATTACK), stats.get(Stat.DEFENSE),
                stats.get(Stat.SPECIAL_ATTACK), stats.get(Stat.SPECIAL_DEFENSE), stats.get(Stat.SPEED));

        // Showdown sprites are animated, which suits the battle screen; older forms lack them.
        Sprites sprites = dto.sprites();
        Optional<Sprites> showdown = Optional.ofNullable(sprites.other()).map(PokeApiDtos.OtherSprites::showdown);
        String front = showdown.map(Sprites::frontDefault).orElse(sprites.frontDefault());
        String back = showdown.map(Sprites::backDefault).orElse(sprites.backDefault());

        var moves = dto.moves().stream().map(slot -> slot.move().name()).collect(Collectors.toSet());
        return new Pokemon(dto.id(), dto.name(), types.getFirst(), types.size() > 1 ? types.get(1) : null,
                baseStats, front, back, moves);
    }

    static Move toMove(MoveDto dto) {
        Optional<MoveMeta> meta = Optional.ofNullable(dto.meta());
        String ailment = meta.map(MoveMeta::ailment).map(NamedResource::name)
                .filter(name -> !NO_AILMENT.equals(name))
                .orElse(null);
        List<StatChange> statChanges = Optional.ofNullable(dto.statChanges()).orElse(List.of()).stream()
                .map(change -> new StatChange(toStat(change.stat().name()), change.change()))
                .toList();

        return new Move(dto.id(), dto.name(),
                toType(dto.type().name(), "Move", dto.name()),
                enumOf(DamageClass.class, dto.damageClass().name()),
                dto.power(), dto.accuracy(), dto.pp(), dto.priority(),
                dto.target().name(),
                meta.map(MoveMeta::category).map(NamedResource::name).orElse(null),
                ailment,
                meta.map(MoveMeta::ailmentChance).orElse(0),
                meta.map(MoveMeta::critRate).orElse(0),
                meta.map(MoveMeta::statChance).orElse(0),
                statChanges);
    }

    /** The list endpoint has no sprites, but PokeAPI's sprite repository is addressed by id. */
    static List<PokemonIndexEntry> toIndex(PokeApiDtos.ResourceList list) {
        return list.results().stream()
                .map(resource -> {
                    int id = idFromUrl(resource.url());
                    return new PokemonIndexEntry(id, resource.name(), SPRITE_URL.formatted(id));
                })
                .toList();
    }

    /** List entries carry no id field, only a URL ending in "/{id}/". */
    static int idFromUrl(String url) {
        String trimmed = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        return Integer.parseInt(trimmed.substring(trimmed.lastIndexOf('/') + 1));
    }

    /** "shadow" and "unknown" exist in PokeAPI but not in battle; such entries are not offered. */
    private static Type toType(String slug, String resource, String name) {
        try {
            return enumOf(Type.class, slug);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("%s not supported: %s (type %s)".formatted(resource, name, slug));
        }
    }

    private static Stat toStat(String slug) {
        return enumOf(Stat.class, slug);
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String slug) {
        return Enum.valueOf(type, slug.toUpperCase().replace('-', '_'));
    }
}
