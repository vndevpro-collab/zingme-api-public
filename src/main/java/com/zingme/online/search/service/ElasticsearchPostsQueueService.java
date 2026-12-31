package com.zingme.online.search.service;

import com.zingme.online.search.config.ElasticsearchQueueConfig;
import com.zingme.online.search.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ElasticsearchPostsQueueService {

    private final RabbitTemplate rabbitTemplate;

    public void addElasticsearchIndexJob(
            String postId,
            String indexName
    ) {
        rabbitTemplate.convertAndSend(
                ElasticsearchQueueConfig.INDEX_QUEUE,
                new ElasticsearchPostJob(postId, indexName)
        );
    }

    public void addElasticsearchUpdateJob(
            String postId,
            String indexName
    ) {
        rabbitTemplate.convertAndSend(
                ElasticsearchQueueConfig.UPDATE_QUEUE,
                new ElasticsearchPostJob(postId, indexName)
        );
    }

    public void addElasticsearchAsyncIndexJob(String indexName) {
        rabbitTemplate.convertAndSend(
                ElasticsearchQueueConfig.ASYNC_QUEUE,
                new ElasticsearchAsyncJob(indexName)
        );
    }

    public void addBulkSyncJob(int page, int limit) {
        rabbitTemplate.convertAndSend(
                ElasticsearchQueueConfig.BULK_SYNC_QUEUE,
                new ElasticsearchBulkSyncJob(page, limit)
        );
    }
}