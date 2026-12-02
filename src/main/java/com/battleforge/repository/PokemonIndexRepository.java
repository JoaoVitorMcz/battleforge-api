package com.battleforge.repository;

import com.battleforge.domain.model.PokemonIndexEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PokemonIndexRepository extends JpaRepository<PokemonIndexEntry, Integer> {

    Page<PokemonIndexEntry> findByNameContainingIgnoreCase(String search, Pageable pageable);
}
