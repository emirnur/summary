package net.emirgroup.summary.client;

import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UserPostsClientTest {

    private MockRestServiceServer server;
    private UserPostsClient client;

    @BeforeEach
    void setUp() {
        Builder builder = RestClient.builder().baseUrl("https://example.com");
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        client = new UserPostsClient(restClient, restClient);
    }

    @Test
    void fetchesUserAndPostsWithExpectedPaths() {
        server.expect(requestTo("https://example.com/users/7"))
                .andRespond(withSuccess("""
                        {"id":7,"name":"Ada","username":"ada","email":"ada@example.com","address":{"city":"Paris"}}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://example.com/posts?userId=7"))
                .andRespond(withSuccess("""
                        [{"userId":7,"id":12,"title":"Title","body":"Body"}]
                        """, MediaType.APPLICATION_JSON));

        assertEquals(new User(7, "Ada", "ada", "ada@example.com"), client.getUser(7));
        assertEquals(List.of(new Post(7, 12, "Title", "Body")), client.getPosts(7));
        server.verify();
    }

    @Test
    void propagatesMissingUser() {
        server.expect(requestTo("https://example.com/users/7")).andRespond(withResourceNotFound());

        assertThrows(HttpClientErrorException.NotFound.class, () -> client.getUser(7));
        server.verify();
    }

    @Test
    void rejectsEmptyPostsBody() {
        server.expect(requestTo("https://example.com/posts?userId=7"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> client.getPosts(7));
        server.verify();
    }

    @Test
    void propagatesPostsServerError() {
        server.expect(requestTo("https://example.com/posts?userId=7"))
                .andRespond(withServerError());

        assertThrows(HttpServerErrorException.class, () -> client.getPosts(7));
        server.verify();
    }

    @Test
    void returnsImmutablePosts() {
        server.expect(requestTo("https://example.com/posts?userId=7"))
                .andRespond(withSuccess("""
                        [{"userId":7,"id":12,"title":"Title","body":"Body"}]
                        """, MediaType.APPLICATION_JSON));

        List<Post> posts = client.getPosts(7);

        assertThrows(UnsupportedOperationException.class, () -> posts.set(0, new Post(7, 13, "Other", "Other")));
        server.verify();
    }

}