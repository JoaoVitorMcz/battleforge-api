package com.battleforge.controller;

import com.battleforge.dto.MoveResponse;
import com.battleforge.service.MoveCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/moves")
@Validated
@Tag(name = "Catalog")
public class MoveController {

    private final MoveCatalogService catalogService;

    public MoveController(MoveCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/{name}")
    @Operation(summary = "Move details, including the effect data the battle engine uses")
    public MoveResponse findByName(
            @PathVariable @Pattern(regexp = CatalogNames.SLUG, message = CatalogNames.SLUG_MESSAGE) String name) {
        return MoveResponse.from(catalogService.findByName(name));
    }
}
