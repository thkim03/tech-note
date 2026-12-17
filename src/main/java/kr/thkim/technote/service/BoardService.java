package kr.thkim.technote.service;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.domain.Post;
import kr.thkim.technote.dto.BoardForm;
import kr.thkim.technote.dto.BoardSummaryDto;
import kr.thkim.technote.exception.ResourceNotFoundException;
import kr.thkim.technote.repository.BoardRepository;
import kr.thkim.technote.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private final BoardRepository boardRepository;
    private final PostRepository postRepository;

    public List<Board> findAllBoards() {
        return boardRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    public List<Board> findWritableBoards(boolean isAdmin) {
        if (isAdmin) {
            return boardRepository.findAllByOrderBySortOrderAscIdAsc();
        }
        return boardRepository.findByAdminOnlyFalseOrderBySortOrderAscIdAsc();
    }

    public List<BoardSummaryDto> findBoardSummaries() {
        return findAllBoards().stream()
                .map(board -> {
                    long count = postRepository.countByBoardId(board.getId());
                    Post latest = postRepository.findFirstByBoardIdOrderByIdDesc(board.getId()).orElse(null);
                    return new BoardSummaryDto(board, count, latest);
                })
                .toList();
    }

    public Board findById(Long id) {
        return boardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 게시판입니다. id=" + id));
    }

    public Board findBySlug(String slug) {
        return boardRepository.findBySlugIgnoreCase(slug)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 게시판입니다: " + slug));
    }

    public Optional<Board> findOptionalBySlug(String slug) {
        if (slug == null || slug.isBlank() || "all".equalsIgnoreCase(slug)) {
            return Optional.empty();
        }
        return boardRepository.findBySlugIgnoreCase(slug.trim());
    }

    public Optional<Board> findOptionalByName(String name) {
        if (name == null || name.isBlank() || "전체".equals(name)) {
            return Optional.empty();
        }
        return boardRepository.findByNameIgnoreCase(name.trim());
    }

    public long countPostsInBoard(Long boardId) {
        return postRepository.countByBoardId(boardId);
    }

    @Transactional
    public Long createBoard(BoardForm form) {
        String slug = normalizeSlug(form.getSlug());
        String name = form.getName().trim();
        String icon = normalizeIcon(form.getIcon());

        if (boardRepository.existsBySlugIgnoreCase(slug)) {
            throw new IllegalArgumentException("이미 사용 중인 슬러그(URL 경로)입니다: " + slug);
        }
        if (boardRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("이미 존재하는 게시판 이름입니다: " + name);
        }

        Board board = Board.builder()
                .slug(slug)
                .name(name)
                .description(form.getDescription() == null ? "" : form.getDescription().trim())
                .icon(icon)
                .sortOrder(form.getSortOrder())
                .adminOnly(form.isAdminOnly())
                .build();

        return boardRepository.save(board).getId();
    }

    @Transactional
    public void updateBoard(Long id, BoardForm form) {
        Board board = findById(id);
        String slug = normalizeSlug(form.getSlug());
        String name = form.getName().trim();
        String icon = normalizeIcon(form.getIcon());

        if (boardRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new IllegalArgumentException("이미 사용 중인 슬러그(URL 경로)입니다: " + slug);
        }
        if (boardRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException("이미 존재하는 게시판 이름입니다: " + name);
        }

        board.update(
                slug,
                name,
                form.getDescription() == null ? "" : form.getDescription().trim(),
                icon,
                form.getSortOrder(),
                form.isAdminOnly()
        );
    }

    @Transactional
    public void deleteBoard(Long id) {
        Board board = findById(id);
        long postCount = postRepository.countByBoardId(id);
        if (postCount > 0) {
            throw new IllegalStateException(
                    "'" + board.getName() + "' 게시판에 게시글 " + postCount + "개가 남아 있어 삭제할 수 없습니다. 먼저 게시글을 삭제하거나 다른 게시판으로 이동해주세요."
            );
        }
        boardRepository.delete(board);
    }

    private String normalizeSlug(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase();
    }

    private String normalizeIcon(String raw) {
        return (raw == null || raw.isBlank()) ? "📋" : raw.trim();
    }
}
