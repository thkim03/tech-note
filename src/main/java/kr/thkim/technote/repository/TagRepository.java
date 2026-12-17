package kr.thkim.technote.repository;

import kr.thkim.technote.domain.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {

    Optional<Tag> findByNameIgnoreCase(String name);

    @Query("""
        SELECT t FROM Tag t
        JOIN PostTag pt ON pt.tag = t
        GROUP BY t
        ORDER BY COUNT(pt) DESC, t.name ASC
    """)
    List<Tag> findPopularTags(Pageable pageable);
}
