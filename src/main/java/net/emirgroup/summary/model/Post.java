package net.emirgroup.summary.model;

/**
 * Represents a user-created post retrieved from the posts service.
 */
public record Post(
        long userId,
        long id,
        String title,
        String body
) {
}
