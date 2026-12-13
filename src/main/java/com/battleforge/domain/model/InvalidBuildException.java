package com.battleforge.domain.model;

import java.util.List;

/** A team member build breaks the rules. Lists every violation, not just the first one found. */
public class InvalidBuildException extends RuntimeException {

    private final List<String> violations;

    public InvalidBuildException(List<String> violations) {
        super("Invalid build: " + String.join("; ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
