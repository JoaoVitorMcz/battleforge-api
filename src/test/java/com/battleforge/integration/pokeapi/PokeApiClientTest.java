package com.battleforge.integration.pokeapi;

import static com.battleforge.PokeApiFixtures.fixture;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.battleforge.domain.model.DamageClass;
import com.battleforge.domain.model.Move;
import com.battleforge.domain.model.Pokemon;
import com.battleforge.domain.model.PokemonIndexEntry;
import com.battleforge.domain.model.Stat;
import com.battleforge.domain.model.StatChange;
import com.battleforge.domain.model.Type;
import com.battleforge.exception.PokeApiUnavailableException;
import com.battleforge.exception.ResourceNotFoundException;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

/** Fixtures under resources/pokeapi are unedited PokeAPI responses. */
class PokeApiClientTest {

    @RegisterExtension
    static WireMockExtension pokeApi = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private PokeApiClient client;

    @BeforeEach
    void setUp() {
        // Generous timeout: the first request in a fresh JVM can be slow on a loaded machine.
        client = clientWithReadTimeout(Duration.ofSeconds(10));
    }

    private static PokeApiClient clientWithReadTimeout(Duration readTimeout) {
        return new PokeApiClient(RestClient.builder(), new PokeApiProperties(
                pokeApi.baseUrl(), Duration.ofSeconds(5), readTimeout));
    }

    @Test
    void mapsPokemonTypesStatsSpritesAndMoves() {
        pokeApi.stubFor(get("/pokemon/pikachu").willReturn(okJson(fixture("pikachu.json"))));

        Pokemon pikachu = client.fetchPokemon("pikachu");

        assertThat(pikachu.getId()).isEqualTo(25);
        assertThat(pikachu.getName()).isEqualTo("pikachu");
        assertThat(pikachu.getTypes()).containsExactly(Type.ELECTRIC);
        assertThat(pikachu.getBaseStats()).satisfies(stats -> {
            assertThat(stats.hp()).isEqualTo(35);
            assertThat(stats.attack()).isEqualTo(55);
            assertThat(stats.defense()).isEqualTo(40);
            assertThat(stats.specialAttack()).isEqualTo(50);
            assertThat(stats.specialDefense()).isEqualTo(50);
            assertThat(stats.speed()).isEqualTo(90);
        });
        assertThat(pikachu.getFrontSpriteUrl()).endsWith("/other/showdown/25.gif");
        assertThat(pikachu.getBackSpriteUrl()).endsWith("/other/showdown/back/25.gif");
        assertThat(pikachu.getLearnableMoves()).hasSize(109).contains("thunderbolt", "mega-punch");
        assertThat(pikachu.canLearn("thunderbolt")).isTrue();
    }

    @Test
    void mapsDamagingMoveWithSecondaryAilment() {
        pokeApi.stubFor(get("/move/thunderbolt").willReturn(okJson(fixture("thunderbolt.json"))));

        Move thunderbolt = client.fetchMove("thunderbolt");

        assertThat(thunderbolt.getType()).isEqualTo(Type.ELECTRIC);
        assertThat(thunderbolt.getDamageClass()).isEqualTo(DamageClass.SPECIAL);
        assertThat(thunderbolt.getPower()).isEqualTo(90);
        assertThat(thunderbolt.getAccuracy()).isEqualTo(100);
        assertThat(thunderbolt.getPp()).isEqualTo(15);
        assertThat(thunderbolt.getPriority()).isZero();
        assertThat(thunderbolt.getTarget()).isEqualTo("selected-pokemon");
        assertThat(thunderbolt.getCategory()).isEqualTo("damage-ailment");
        assertThat(thunderbolt.getAilment()).isEqualTo("paralysis");
        assertThat(thunderbolt.getAilmentChance()).isEqualTo(10);
        assertThat(thunderbolt.getStatChanges()).isEmpty();
    }

    @Test
    void mapsStatusMoveWithStatChangesAndNoAilment() {
        pokeApi.stubFor(get("/move/swords-dance").willReturn(okJson(fixture("swords-dance.json"))));

        Move swordsDance = client.fetchMove("swords-dance");

        assertThat(swordsDance.getDamageClass()).isEqualTo(DamageClass.STATUS);
        assertThat(swordsDance.getPower()).isNull();
        assertThat(swordsDance.getAccuracy()).isNull();
        assertThat(swordsDance.getTarget()).isEqualTo("user");
        assertThat(swordsDance.getAilment()).isNull();
        assertThat(swordsDance.getStatChanges()).containsExactly(new StatChange(Stat.ATTACK, 2));
    }

    @Test
    void readsIdsAndSpritesForTheNameIndexFromResourceUrls() {
        pokeApi.stubFor(get(urlPathEqualTo("/pokemon")).willReturn(okJson(fixture("pokemon-list.json"))));

        List<PokemonIndexEntry> index = client.fetchPokemonIndex();

        assertThat(index).extracting(PokemonIndexEntry::getId).containsExactly(1, 2, 3);
        assertThat(index).extracting(PokemonIndexEntry::getName).containsExactly("bulbasaur", "ivysaur", "venusaur");
        assertThat(index.getFirst().getSpriteUrl()).endsWith("/sprites/pokemon/1.png");
        pokeApi.verify(getRequestedFor(
                urlEqualTo("/pokemon?limit=2000")));
    }

    @Test
    void unknownNameBecomesNotFound() {
        pokeApi.stubFor(get("/pokemon/missingno").willReturn(aResponse().withStatus(404).withBody("Not Found")));

        assertThatThrownBy(() -> client.fetchPokemon("missingno"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missingno");
    }

    @Test
    void serverErrorBecomesUnavailable() {
        pokeApi.stubFor(get("/move/tackle").willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> client.fetchMove("tackle")).isInstanceOf(PokeApiUnavailableException.class);
    }

    @Test
    void timeoutBecomesUnavailable() {
        pokeApi.stubFor(get("/move/tackle").willReturn(okJson("{}").withFixedDelay(2000)));
        PokeApiClient impatientClient = clientWithReadTimeout(Duration.ofMillis(300));

        assertThatThrownBy(() -> impatientClient.fetchMove("tackle"))
                .isInstanceOf(PokeApiUnavailableException.class);
    }
}
