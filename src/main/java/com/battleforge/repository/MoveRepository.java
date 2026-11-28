package com.battleforge.repository;

import com.battleforge.domain.model.Move;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoveRepository extends JpaRepository<Move, Integer> {

    Optional<Move> findByName(String name);
}
