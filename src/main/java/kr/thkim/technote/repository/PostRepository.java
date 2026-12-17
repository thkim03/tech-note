package kr.thkim.technote.repository;

import kr.thkim.technote.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = {"member", "board"})
    @Query(
        value = """
            SELECT DISTINCT p FROM Post p
            JOIN p.board b
            LEFT JOIN p.postTags pt
            LEFT JOIN pt.tag t
            WHERE (:boardSlug = '' OR :boardSlug = 'all' OR LOWER(b.slug) = LOWER(:boardSlug))
              AND (:category = '' OR :category = '전체' OR b.name = :category)
              AND (:tag = '' OR LOWER(t.name) = LOWER(:tag))
              AND (:keyword = '' OR
                   LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(p.member.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(t.name) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!')
        """,
        countQuery = """
            SELECT COUNT(DISTINCT p) FROM Post p
            JOIN p.board b
            LEFT JOIN p.postTags pt
            LEFT JOIN pt.tag t
            WHERE (:boardSlug = '' OR :boardSlug = 'all' OR LOWER(b.slug) = LOWER(:boardSlug))
              AND (:category = '' OR :category = '전체' OR b.name = :category)
              AND (:tag = '' OR LOWER(t.name) = LOWER(:tag))
              AND (:keyword = '' OR
                   LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(p.member.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(t.name) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!')
        """
    )
    Page<Post> searchPosts(@Param("boardSlug") String boardSlug,
                           @Param("category") String category,
                           @Param("tag") String tag,
                           @Param("keyword") String keyword,
                           Pageable pageable);

    @EntityGraph(attributePaths = {"member", "board", "comments", "comments.member"})
    Optional<Post> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"member", "board"})
    Page<Post> findByMemberUsernameOrderByIdDesc(String username, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "board"})
    Page<Post> findByMemberIdOrderByIdDesc(Long memberId, Pageable pageable);

    List<Post> findByMemberId(Long memberId);

    long countByMemberUsername(String username);

    long countByMemberId(Long memberId);

    long countByBoardId(Long boardId);

    @EntityGraph(attributePaths = {"member", "board"})
    Optional<Post> findFirstByBoardIdOrderByIdDesc(Long boardId);
}
