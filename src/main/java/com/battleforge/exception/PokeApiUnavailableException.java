package com.battleforge.exception;

/** PokeAPI failed or timed out; the data may exist, we just cannot fetch it right now. */
public class PokeApiUnavailableException extends RuntimeException {

    public PokeApiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
