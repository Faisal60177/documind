package com.documind.chat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChatProperties.class)
class ChatConfig {

    /** Streaming answers block on the network for a long time, which suits virtual threads. */
    @Bean(name = "chatExecutor", destroyMethod = "shutdownNow")
    ExecutorService chatExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
