package net.emirgroup.summary.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Represents a user retrieved from the users service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record User(
        long id,
        String name,
        String username,
        String email
) {
}
