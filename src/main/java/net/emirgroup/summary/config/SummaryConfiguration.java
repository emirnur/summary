package net.emirgroup.summary.config;

import net.emirgroup.summary.client.UserPostsClient;
import net.emirgroup.summary.client.UserPostsGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Spring configuration for summary aggregation infrastructure.
 */
@Configuration
public class SummaryConfiguration {

    /**
     * Creates an executor service for running summary-related tasks using a new virtual thread for each submitted task.
     *
     * @return an executor service backed by virtual threads
     */
    @Bean(destroyMethod = "close")
    ExecutorService summaryExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Creates a gateway for retrieving users and their posts from the configured upstream service.
     *
     * @param builder the RestClient builder used to create clients for upstream requests
     * @param baseUrl the base URL of the upstream service
     * @param connectTimeout the connection timeout used by both upstream clients
     * @param usersReadTimeout the read timeout used when retrieving user data
     * @param postsReadTimeout the read timeout used when retrieving post data
     * @return a user posts gateway backed by separate clients for users and posts
     */
    @Bean
    UserPostsGateway userPostsGateway(Builder builder,
                                      @Value("${summary.upstream-base-url}") String baseUrl,
                                      @Value("${summary.connect-timeout}") Duration connectTimeout,
                                      @Value("${summary.users.read-timeout}") Duration usersReadTimeout,
                                      @Value("${summary.posts.read-timeout}") Duration postsReadTimeout) {
        return new UserPostsClient(
                client(builder, baseUrl, connectTimeout, usersReadTimeout),
                client(builder, baseUrl, connectTimeout, postsReadTimeout));
    }

    private RestClient client(Builder builder, String baseUrl, Duration connectTimeout, Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return builder.clone().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
