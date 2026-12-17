package kr.thkim.technote.repository;

import kr.thkim.technote.domain.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = {"post", "post.board"})
    Page<Comment> findByMemberUsernameOrderByIdDesc(String username, Pageable pageable);

    @EntityGraph(attributePaths = {"post", "post.board"})
    Page<Comment> findByMemberIdOrderByIdDesc(Long memberId, Pageable pageable);

    List<Comment> findByMemberId(Long memberId);

    long countByMemberUsername(String username);

    long countByMemberId(Long memberId);
}
