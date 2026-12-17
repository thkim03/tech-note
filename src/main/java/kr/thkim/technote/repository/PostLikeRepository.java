package kr.thkim.technote.repository;

import kr.thkim.technote.domain.PostLike;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    Optional<PostLike> findByPostIdAndMemberId(Long postId, Long memberId);

    boolean existsByPostIdAndMemberUsername(Long postId, String username);

    @EntityGraph(attributePaths = {"post"})
    List<PostLike> findByMemberId(Long memberId);

    long countByMemberId(Long memberId);
}
