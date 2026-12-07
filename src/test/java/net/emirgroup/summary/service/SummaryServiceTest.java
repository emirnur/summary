package net.emirgroup.summary.service;

import net.emirgroup.summary.client.UserPostsGateway;
import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.Summary;
import net.emirgroup.summary.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class SummaryServiceTest {

    @Mock
    private UserPostsGateway gateway;
    private final User user = new User(1, "Ada", "ada", "ada@example.com");
    private ExecutorService executor;
    private SummaryService service;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        service = new SummaryService(gateway, executor, Duration.ofMillis(3500));
    }

    @AfterEach
    void tearDown() {
        executor.close();
    }

    @Test
    void startsBothRequestsBeforeEitherCompletes() {
        CountDownLatch started = new CountDownLatch(2);
        when(gateway.getUser(1)).thenAnswer(invocation -> {
            started.countDown();
            assertTrue(started.await(1, TimeUnit.SECONDS));
            return user;
        });
        Post post = new Post(1, 10, "Title", "Body");
        when(gateway.getPosts(1)).thenAnswer(invocation -> {
            started.countDown();
            assertTrue(started.await(1, TimeUnit.SECONDS));
            return List.of(post);
        });

        Summary summary = service.getSummary(1);

        assertEquals(user, summary.user());
        assertEquals(List.of(post), summary.posts());
        assertTrue(summary.postsAvailable());
    }

    @Test
    void emptyPostsAreAvailableNotAnError() {
        when(gateway.getUser(1)).thenReturn(user);
        when(gateway.getPosts(1)).thenReturn(List.of());

        Summary summary = service.getSummary(1);

        assertTrue(summary.postsAvailable());
        assertTrue(summary.posts().isEmpty());
    }

    @Test
    void postsFailureReturnsExplicitPartialResult() {
        when(gateway.getUser(1)).thenReturn(user);
        when(gateway.getPosts(1)).thenThrow(new ResourceAccessException("posts offline"));

        Summary summary = service.getSummary(1);

        assertEquals(user, summary.user());
        assertEquals(List.of(), summary.posts());
        assertFalse(summary.postsAvailable());
    }

    @Test
    void postsHttp500ReturnsExplicitPartialResult() {
        when(gateway.getUser(1)).thenReturn(user);
        when(gateway.getPosts(1)).thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));

        Summary summary = service.getSummary(1);

        assertEquals(user, summary.user());
        assertEquals(List.of(), summary.posts());
        assertFalse(summary.postsAvailable());
    }

    @Test
    void slowPostsWithinDeadlineAreIncluded() {
        service = new SummaryService(gateway, executor, Duration.ofMillis(500));
        when(gateway.getUser(1)).thenReturn(user);
        Post post = new Post(1, 10, "Late", "Late");
        when(gateway.getPosts(1)).thenAnswer(invocation -> {
            Thread.sleep(50);
            return List.of(post);
        });

        Summary summary = service.getSummary(1);

        assertTrue(summary.postsAvailable());
        assertEquals(List.of(post), summary.posts());
    }

    @Test
    void postsStillUnavailableAfterTheDeadline(CapturedOutput output) {
        service = new SummaryService(gateway, executor, Duration.ofMillis(200));
        CountDownLatch release = new CountDownLatch(1);
        when(gateway.getUser(1)).thenReturn(user);
        when(gateway.getPosts(1)).thenAnswer(invocation -> {
            release.await(3, TimeUnit.SECONDS);
            return List.of(new Post(1, 10, "Late", "Late"));
        });

        try {
            long start = System.nanoTime();
            Summary summary = service.getSummary(1);

            assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) < 1500);
            assertFalse(summary.postsAvailable());
            assertEquals(List.of(), summary.posts());
            assertTrue(output.getAll().contains("Posts unavailable for user 1"));
        } finally {
            release.countDown();
        }
    }

    @Test
    void missingUserIsNotReplacedByPartialResult() {
        when(gateway.getUser(1)).thenThrow(HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", new HttpHeaders(), new byte[0], null));
        when(gateway.getPosts(1)).thenReturn(List.of());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () -> service.getSummary(1));

        assertEquals(404, failure.getStatusCode().value());
    }

    @Test
    void userServiceFailureIsBadGateway() {
        when(gateway.getUser(1)).thenThrow(new ResourceAccessException("users offline"));
        when(gateway.getPosts(1)).thenReturn(List.of());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () -> service.getSummary(1));

        assertEquals(502, failure.getStatusCode().value());
    }

    @Test
    void missingUserBodyIsBadGateway() {
        when(gateway.getUser(1)).thenReturn(null);
        when(gateway.getPosts(1)).thenReturn(List.of());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () -> service.getSummary(1));

        assertEquals(502, failure.getStatusCode().value());
    }

    @Test
    void userWithoutIdIsBadGateway() {
        when(gateway.getUser(1)).thenReturn(new User(0, "Ada", "ada", "ada@example.com"));
        when(gateway.getPosts(1)).thenReturn(List.of());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () -> service.getSummary(1));

        assertEquals(502, failure.getStatusCode().value());
    }

}