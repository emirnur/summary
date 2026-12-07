package net.emirgroup.summary.model;

import java.util.List;

/**
 * Represents an aggregated summary for a user, including the user details,
 * the user's posts when available, and an availability indicator for the
 * posts data.
 */
public record Summary(
        User user,
        List<Post> posts,
        boolean postsAvailable
) {
}
