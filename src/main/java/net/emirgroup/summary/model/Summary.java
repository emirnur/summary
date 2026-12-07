package net.emirgroup.summary.model;

import java.util.List;

public record Summary(
        User user,
        List<Post> posts,
        boolean postsAvailable
) {
}
