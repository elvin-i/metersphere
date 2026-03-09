package io.metersphere.execute.engine.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
public class ExecuteEngineConfig {

    private static ExecutorService executorService;

    private static StringRedisTemplate stringRedisTemplate;
    
    @Value("${metersphere.execute-engine.pool-size:10}")
    private int poolSize;
    
    @Value("${metersphere.execute-engine.queue-size:100}")
    private int queueSize;

    @PostConstruct
    public void init() {
        executorService = new ThreadPoolExecutor(
                poolSize,
                poolSize * 2,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueSize),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    @PreDestroy
    public void destroy() {
        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    public static ExecutorService getExecutorService() {
        return executorService;
    }

    public static StringRedisTemplate getRedisTemplate() {
        return stringRedisTemplate;
    }

    @Resource
    public void setStringRedisTemplate(StringRedisTemplate stringRedisTemplate) {
        ExecuteEngineConfig.stringRedisTemplate = stringRedisTemplate;
    }

    public int getPoolSize() {
        return poolSize;
    }
}
