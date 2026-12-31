package com.zingme.online.search.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ElasticsearchQueueConfig {

    public static final String INDEX_QUEUE = "elasticsearch_posts";
    public static final String UPDATE_QUEUE = "elasticsearch_update_posts";
    public static final String ASYNC_QUEUE = "elasticsearch_posts_async";
    public static final String BULK_SYNC_QUEUE = "elasticsearch_bulk_sync_posts";

    @Bean
    public Queue elasticsearchIndexQueue() {
        return new Queue(INDEX_QUEUE, true);
    }

    @Bean
    public Queue elasticsearchUpdateQueue() {
        return new Queue(UPDATE_QUEUE, true);
    }

    @Bean
    public Queue elasticsearchAsyncQueue() {
        return new Queue(ASYNC_QUEUE, true);
    }

    @Bean
    public Queue elasticsearchBulkSyncQueue() {
        return new Queue(BULK_SYNC_QUEUE, true);
    }
}