package net.emirgroup.summary.client;

import lombok.RequiredArgsConstructor;
import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.User;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

/**
 * RestClient-based implementation of {@link UserPostsGateway} that retrieves user
 * details and user posts from upstream HTTP services.
 */
@RequiredArgsConstructor
public class UserPostsClient  implements UserPostsGateway {

    private final RestClient userClient;
    private final RestClient postClient;

    @Override
    public User getUser(long id) {
        return userClient.get().uri("/users/{id}", id).retrieve().body(User.class);
    }

    @Override
    public List<Post> getPosts(long id) {
        Post[] result = postClient.get().uri("/posts?userId={id}", id).retrieve().body(Post[].class);
        if (result == null) {
            throw new IllegalStateException("Posts response has no body");
        }
        return List.copyOf(Arrays.asList(result));
    }
}
