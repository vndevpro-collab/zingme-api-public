package com.zingme.online.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final ElasticsearchClient elasticsearchClient;

    public List<String> searchVideos(String keyword) throws IOException {

        SearchResponse<Map> response = elasticsearchClient.search(s -> s
                        .index("videos_zingme")
                        .query(q -> q.bool(b -> b
                                .should(sh -> sh.matchPhrasePrefix(m -> m
                                        .field("title")
                                        .query(keyword)
                                ))
                                .should(sh -> sh.matchPhrasePrefix(m -> m
                                        .field("titleNoSign")
                                        .query(keyword)
                                ))
                                .should(sh -> sh.matchPhrasePrefix(m -> m
                                        .field("uploadedBy.fullname")
                                        .query(keyword)
                                ))
                        )),
                Map.class
        );

        return response.hits().hits()
                .stream()
                .map(Hit::id)
                .toList();
    }

    public List<String> searchPosts(String keyword) throws IOException {

        SearchResponse<Map> response = elasticsearchClient.search(s -> s
                        .index("posts_zingme")
                        .query(q -> q.bool(b -> b
                                .should(sh -> sh.matchPhrasePrefix(m -> m
                                        .field("title")
                                        .query(keyword)
                                ))
                                .should(sh -> sh.matchPhrasePrefix(m -> m
                                        .field("user.fullname")
                                        .query(keyword)
                                ))
                        )),
                Map.class
        );

        return response.hits().hits()
                .stream()
                .map(Hit::id)
                .toList();
    }

    public List<String> searchUsers(String keyword) throws IOException {

        SearchResponse<Map> response = elasticsearchClient.search(s -> s
                        .index("users_zingme")
                        .query(q -> q.multiMatch(m -> m
                                .query(keyword)
                                .fields(
                                        "fullname^5",
                                        "username",
                                        "email^2"
                                )
                                .fuzziness("AUTO")
                                .type(co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType.BestFields)
                        )),
                Map.class
        );

        return response.hits().hits()
                .stream()
                .map(Hit::id)
                .toList();
    }
}