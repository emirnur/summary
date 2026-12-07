package net.emirgroup.summary.service;

import lombok.extern.slf4j.Slf4j;
import net.emirgroup.summary.client.UserPostsGateway;
import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.Summary;
import net.emirgroup.summary.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service responsible for building aggregated user summaries from user and post data.
 */
@Slf4j
@Service
public class SummaryService {
    private final UserPostsGateway gateway;
    private final ExecutorService executor;
    private final Duration postsDeadline;

    public SummaryService(UserPostsGateway gateway,
                          ExecutorService executor,
                          @Value("${summary.posts.deadline}") Duration postsDeadline) {
        this.gateway = gateway;
        this.executor = executor;
        this.postsDeadline = postsDeadline;
    }

    /**
     * Retrieves an aggregated summary for the user identified by the given id.
     *
     * @param id the identifier of the user whose summary is to be retrieved
     * @return the summary containing the user details, available posts, and posts availability status
     * @throws ResponseStatusException if the user is not found, the user service is unavailable, or
     *                                 the user response is invalid
     */
    public Summary getSummary(long id) {
        CompletableFuture<User> userFuture = CompletableFuture.supplyAsync(() -> gateway.getUser(id), executor);
        CompletableFuture<PostsResult> postsFuture = CompletableFuture.supplyAsync(
                        () -> new PostsResult(gateway.getPosts(id), true), executor)
                .orTimeout(postsDeadline.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionally(failure -> {
                    log.warn("Posts unavailable for user {}", id, failure);
                    return PostsResult.unavailable();
                });

        User user;
        try {
            user = userFuture.join();
        } catch (CompletionException failure) {
            if (failure.getCause() instanceof HttpClientErrorException.NotFound) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found", failure.getCause());
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User service unavailable", failure.getCause());
        }
        if (user == null || user.id() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid user response");
        }

        PostsResult posts = postsFuture.join();
        return new Summary(user, posts.posts(), posts.available());
    }

    private record PostsResult(
            List<Post> posts,
            boolean available
    ) {
        static PostsResult unavailable() {
            return new PostsResult(List.of(), false);
        }
    }
}
