package net.emirgroup.summary.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record User(
        long id,
        String name,
        String username,
        String email
) {
}
