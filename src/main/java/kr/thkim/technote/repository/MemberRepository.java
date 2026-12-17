package kr.thkim.technote.repository;

import kr.thkim.technote.domain.Member;
import kr.thkim.technote.domain.MemberStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByNickname(String nickname);

    boolean existsByNicknameAndIdNot(String nickname, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByStatus(MemberStatus status);

    long countByRole(String role);

    long countByRoleAndStatus(String role, MemberStatus status);

    @Query(
        value = """
            SELECT m FROM Member m
            WHERE (:keyword = '' OR
                   LOWER(m.username) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(m.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   (m.email IS NOT NULL AND LOWER(m.email) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'))
              AND (:role = '' OR m.role = :role)
        """,
        countQuery = """
            SELECT COUNT(m) FROM Member m
            WHERE (:keyword = '' OR
                   LOWER(m.username) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(m.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   (m.email IS NOT NULL AND LOWER(m.email) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'))
              AND (:role = '' OR m.role = :role)
        """
    )
    Page<Member> searchMembers(@Param("keyword") String keyword,
                               @Param("role") String role,
                               Pageable pageable);

    @Query(
        value = """
            SELECT m FROM Member m
            WHERE (:keyword = '' OR
                   LOWER(m.username) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(m.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   (m.email IS NOT NULL AND LOWER(m.email) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'))
              AND (:role = '' OR m.role = :role)
              AND m.status = :status
        """,
        countQuery = """
            SELECT COUNT(m) FROM Member m
            WHERE (:keyword = '' OR
                   LOWER(m.username) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   LOWER(m.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!' OR
                   (m.email IS NOT NULL AND LOWER(m.email) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'))
              AND (:role = '' OR m.role = :role)
              AND m.status = :status
        """
    )
    Page<Member> searchMembersByStatus(@Param("keyword") String keyword,
                                       @Param("role") String role,
                                       @Param("status") MemberStatus status,
                                       Pageable pageable);
}
