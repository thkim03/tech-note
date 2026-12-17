package kr.thkim.technote.repository;

import kr.thkim.technote.domain.Board;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {

    List<Board> findAllByOrderBySortOrderAscIdAsc();

    List<Board> findByAdminOnlyFalseOrderBySortOrderAscIdAsc();

    Optional<Board> findBySlugIgnoreCase(String slug);

    Optional<Board> findByNameIgnoreCase(String name);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
