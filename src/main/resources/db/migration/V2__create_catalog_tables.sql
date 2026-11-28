-- Catalog cache: rows are written once from PokeAPI and only read afterwards.
-- Ids are PokeAPI ids, not generated, so a cached row maps 1:1 to its source.

CREATE TABLE pokemon_index (
    id         INTEGER      NOT NULL,
    name       VARCHAR(60)  NOT NULL,
    sprite_url VARCHAR(255),
    CONSTRAINT pk_pokemon_index PRIMARY KEY (id),
    CONSTRAINT uq_pokemon_index_name UNIQUE (name)
);

CREATE TABLE pokemon (
    id                   INTEGER      NOT NULL,
    name                 VARCHAR(60)  NOT NULL,
    primary_type         VARCHAR(10)  NOT NULL,
    secondary_type       VARCHAR(10),
    base_hp              INTEGER      NOT NULL,
    base_attack          INTEGER      NOT NULL,
    base_defense         INTEGER      NOT NULL,
    base_special_attack  INTEGER      NOT NULL,
    base_special_defense INTEGER      NOT NULL,
    base_speed           INTEGER      NOT NULL,
    front_sprite_url     VARCHAR(255),
    back_sprite_url      VARCHAR(255),
    CONSTRAINT pk_pokemon PRIMARY KEY (id),
    CONSTRAINT uq_pokemon_name UNIQUE (name)
);

-- Move names, not a foreign key to moves: move details are cached lazily, one at a time.
CREATE TABLE pokemon_moves (
    pokemon_id INTEGER     NOT NULL,
    move_name  VARCHAR(60) NOT NULL,
    CONSTRAINT pk_pokemon_moves PRIMARY KEY (pokemon_id, move_name),
    CONSTRAINT fk_pokemon_moves_pokemon FOREIGN KEY (pokemon_id) REFERENCES pokemon (id) ON DELETE CASCADE
);

CREATE TABLE moves (
    id             INTEGER     NOT NULL,
    name           VARCHAR(60) NOT NULL,
    type           VARCHAR(10) NOT NULL,
    damage_class   VARCHAR(10) NOT NULL,
    power          INTEGER,
    accuracy       INTEGER,
    pp             INTEGER     NOT NULL,
    priority       INTEGER     NOT NULL,
    target         VARCHAR(40) NOT NULL,
    category       VARCHAR(40),
    ailment        VARCHAR(30),
    ailment_chance INTEGER     NOT NULL DEFAULT 0,
    crit_rate      INTEGER     NOT NULL DEFAULT 0,
    stat_chance    INTEGER     NOT NULL DEFAULT 0,
    stat_changes   JSONB       NOT NULL DEFAULT '[]'::jsonb,
    CONSTRAINT pk_moves PRIMARY KEY (id),
    CONSTRAINT uq_moves_name UNIQUE (name)
);

COMMENT ON TABLE pokemon_index IS 'Every species name from PokeAPI, loaded once, backing catalog search.';
COMMENT ON COLUMN moves.stat_changes IS 'JSON array of {stat, change} stage changes the move applies.';
