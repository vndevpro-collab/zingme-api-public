package com.zingme.online.posts.repository;

import com.zingme.online.posts.model.Posts;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PostsRepositoryImpl implements PostsRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<Posts> findFeed(
            String userId,
            LocalDateTime cursorCreatedAt,
            String cursorId,
            int limit,
            String keyword,
            String tagName,
            String categoryName,
            List<String> searchPostIds
    ) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Posts> query = cb.createQuery(Posts.class);
        Root<Posts> post = query.from(Posts.class);

        Join<Object, Object> user = post.join("user", JoinType.LEFT);
        Join<Object, Object> category = post.join("category", JoinType.LEFT);
        Join<Object, Object> tags = post.join("tags", JoinType.LEFT);

        List<Predicate> predicates = new ArrayList<>();

        // Chỉ lấy bài viết không thuộc group
        predicates.add(cb.isNull(post.get("group")));

        // Cursor pagination
        if (cursorCreatedAt != null && cursorId != null) {
            Predicate olderDate = cb.lessThan(
                    post.get("createdAt"),
                    cursorCreatedAt
            );

            Predicate sameDateLowerId = cb.and(
                    cb.equal(post.get("createdAt"), cursorCreatedAt),
                    cb.lessThan(post.get("id"), cursorId)
            );

            predicates.add(cb.or(olderDate, sameDateLowerId));
        }

        // Visibility
        if (userId == null || userId.isBlank()) {
            predicates.add(cb.equal(post.get("status"), "public"));
            predicates.add(cb.equal(post.get("moderationStatus"), "public"));
        } else {
            Predicate publicPost = cb.and(
                    cb.equal(post.get("status"), "public"),
                    cb.equal(post.get("moderationStatus"), "public")
            );

            Predicate ownPost = cb.equal(
                    user.get("id"),
                    userId
            );

            predicates.add(cb.or(publicPost, ownPost));
        }

        // Keyword fallback
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";

            Predicate titleMatch = cb.like(
                    cb.lower(post.get("title")),
                    pattern
            );

            Predicate fullnameMatch = cb.like(
                    cb.lower(user.get("fullname")),
                    pattern
            );

            predicates.add(cb.or(titleMatch, fullnameMatch));
        }

        if (searchPostIds != null && !searchPostIds.isEmpty()) {
            predicates.add(post.get("id").in(searchPostIds));
        }

        // Tag
        if (tagName != null && !tagName.isBlank()) {
            predicates.add(
                    cb.equal(tags.get("name"), tagName)
            );
        }

        // Category
        if (categoryName != null && !categoryName.isBlank()) {
            predicates.add(
                    cb.equal(category.get("slug"), categoryName)
            );
        }

        query.select(post)
                .distinct(true)
                .where(predicates.toArray(new Predicate[0]))
                .orderBy(
                        cb.desc(post.get("createdAt")),
                        cb.desc(post.get("id"))
                );

        TypedQuery<Posts> typedQuery = entityManager.createQuery(query);

        return typedQuery
                .setMaxResults(limit)
                .getResultList();
    }
}