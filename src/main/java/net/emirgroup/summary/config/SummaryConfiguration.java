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

@Configuration
public class SummaryConfiguration {

    @Bean(destroyMethod = "close")
    ExecutorService summaryExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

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
