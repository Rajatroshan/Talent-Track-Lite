package talenttrack.shared.config;

import java.util.concurrent.Executor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Configuration for asynchronous email sending.
 * Enables @Async annotation support with a configured thread pool.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Create a thread pool executor for async operations.
     * Used for sending emails asynchronously.
     */
    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);           // Number of threads to keep active
        executor.setMaxPoolSize(10);           // Maximum number of threads
        executor.setQueueCapacity(100);        // Queue capacity for pending tasks
        executor.setThreadNamePrefix("email-");
        executor.initialize();
        return executor;
    }

    /**
     * Create a general purpose executor for other async tasks.
     */
    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(3);
        executor.setMaxPoolSize(6);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("task-");
        executor.initialize();
        return executor;
    }
}
