package net.emirgroup.summary.model;

public record Post(
        long userId,
        long id,
        String title,
        String body
) {
}
