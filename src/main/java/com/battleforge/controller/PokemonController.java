package com.battleforge.controller;

import com.battleforge.dto.PokemonDetailResponse;
import com.battleforge.dto.PokemonSummaryResponse;
import com.battleforge.service.PokemonCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pokemon")
@Validated
@Tag(name = "Catalog")
public class PokemonController {

    private final PokemonCatalogService catalogService;

    public PokemonController(PokemonCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    @Operation(summary = "Search species by name, paginated")
    public Page<PokemonSummaryResponse> search(
            @RequestParam(required = false) @Size(max = 60) String search,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return catalogService.search(search, pageable).map(PokemonSummaryResponse::from);
    }

    @GetMapping("/{name}")
    @Operation(summary = "Species details and learnable moves")
    public PokemonDetailResponse findByName(
            @PathVariable @Pattern(regexp = CatalogNames.SLUG, message = CatalogNames.SLUG_MESSAGE) String name) {
        return PokemonDetailResponse.from(catalogService.findByName(name));
    }
}
