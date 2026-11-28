package com.battleforge.catalog;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.exactly;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.battleforge.PostgresContainerSupport;
import com.battleforge.PokeApiFixtures;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Catalog end to end: real Postgres, PokeAPI replaced by WireMock serving real fixtures.
 * The key property is the cache: a second request must not reach PokeAPI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerSupport.class)
class CatalogIT {

    @RegisterExtension
    static WireMockExtension pokeApi = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void pokeApiUrl(DynamicPropertyRegistry registry) {
        registry.add("battleforge.pokeapi.base-url", pokeApi::baseUrl);
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void pokemonIsFetchedOnceThenServedFromTheDatabase() throws Exception {
        pokeApi.stubFor(WireMock.get("/pokemon/pikachu").willReturn(okJson(PokeApiFixtures.fixture("pikachu.json"))));

        for (String name : new String[] {"pikachu", "Pikachu"}) {
            mvc.perform(get("/api/pokemon/{name}", name))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(25))
                    .andExpect(jsonPath("$.types", contains("ELECTRIC")))
                    .andExpect(jsonPath("$.baseStats.speed").value(90))
                    .andExpect(jsonPath("$.sprites.front").exists())
                    .andExpect(jsonPath("$.learnableMoves", hasItem("thunderbolt")));
        }

        pokeApi.verify(exactly(1), getRequestedFor(urlPathEqualTo("/pokemon/pikachu")));
    }

    @Test
    void moveIsFetchedOnceAndKeepsItsStatChanges() throws Exception {
        pokeApi.stubFor(WireMock.get("/move/swords-dance").willReturn(okJson(PokeApiFixtures.fixture("swords-dance.json"))));

        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/api/moves/swords-dance"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.damageClass").value("STATUS"))
                    .andExpect(jsonPath("$.statChanges[0].stat").value("ATTACK"))
                    .andExpect(jsonPath("$.statChanges[0].change").value(2));
        }

        pokeApi.verify(exactly(1), getRequestedFor(urlPathEqualTo("/move/swords-dance")));
    }

    @Test
    void searchLoadsTheNameIndexOnceAndPaginates() throws Exception {
        pokeApi.stubFor(WireMock.get(urlPathEqualTo("/pokemon")).willReturn(okJson(PokeApiFixtures.fixture("pokemon-list.json"))));

        mvc.perform(get("/api/pokemon").param("search", "SAUR").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("bulbasaur", "ivysaur")))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/api/pokemon").param("search", "ivy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("ivysaur")));

        mvc.perform(get("/api/pokemon").param("sort", "nonexistent"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://battleforge.dev/problems/invalid-sort"));

        pokeApi.verify(exactly(1), getRequestedFor(urlPathEqualTo("/pokemon")));
    }

    @Test
    void unknownPokemonIsNotFound() throws Exception {
        pokeApi.stubFor(WireMock.get("/pokemon/missingno").willReturn(aResponse().withStatus(404)));

        mvc.perform(get("/api/pokemon/missingno"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://battleforge.dev/problems/resource-not-found"));
    }

    @Test
    void pokeApiOutageIsServiceUnavailable() throws Exception {
        pokeApi.stubFor(WireMock.get("/move/tackle").willReturn(aResponse().withStatus(503)));

        mvc.perform(get("/api/moves/tackle"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("https://battleforge.dev/problems/catalog-source-unavailable"));
    }

    @Test
    void numericIdsAndMalformedNamesAreRejected() throws Exception {
        mvc.perform(get("/api/pokemon/25"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://battleforge.dev/problems/validation-failed"));
        mvc.perform(get("/api/moves/{name}", "drop table"))
                .andExpect(status().isBadRequest());

        pokeApi.verify(exactly(0), getRequestedFor(urlPathEqualTo("/pokemon/25")));
    }
}
