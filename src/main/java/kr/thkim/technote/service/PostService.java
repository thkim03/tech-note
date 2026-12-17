package kr.thkim.technote.service;

import kr.thkim.technote.domain.*;
import kr.thkim.technote.dto.CommentForm;
import kr.thkim.technote.dto.PostForm;
import kr.thkim.technote.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import kr.thkim.technote.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private static final int PAGE_SIZE = 5;
    private static final int MAX_TAGS_PER_POST = 8;

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final MemberRepository memberRepository;
    private final PostLikeRepository postLikeRepository;
    private final TagRepository tagRepository;
    private final BoardRepository boardRepository;
    private final FileStorageService fileStorageService;

    public Page<Post> findPosts(String boardSlug, String category, String tag, String keyword, String sortBy, int page) {
        Sort sort = switch (sortBy == null ? "latest" : sortBy) {
            case "likes" -> Sort.by(Sort.Direction.DESC, "likeCount", "id");
            case "views" -> Sort.by(Sort.Direction.DESC, "viewCount", "id");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };
        String cleanBoardSlug = boardSlug == null ? "" : boardSlug.trim();
        String cleanCategory = category == null ? "" : category.trim();
        String normalizedTag = normalizeSingleTag(tag);
        String cleanKeyword = keyword == null ? "" : escapeLike(keyword.trim());
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, sort);
        return postRepository.searchPosts(cleanBoardSlug, cleanCategory, normalizedTag, cleanKeyword, pageable);
    }

    public List<Tag> findPopularTags(int limit) {
        return tagRepository.findPopularTags(PageRequest.of(0, limit));
    }

    public Page<Post> findMyPosts(String username, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE);
        return postRepository.findByMemberUsernameOrderByIdDesc(username, pageable);
    }

    public Page<Comment> findMyComments(String username, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE);
        return commentRepository.findByMemberUsernameOrderByIdDesc(username, pageable);
    }

    public long countMyPosts(String username) {
        return postRepository.countByMemberUsername(username);
    }

    public long countMyComments(String username) {
        return commentRepository.countByMemberUsername(username);
    }

    @Transactional
    public Post getPostAndIncreaseView(Long id) {
        Post post = findById(id);
        post.increaseViewCount();
        return post;
    }

    public Post findById(Long id) {
        return postRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 게시글입니다. id=" + id));
    }

    public boolean hasLikedPost(Long postId, String username) {
        if (username == null) {
            return false;
        }
        return postLikeRepository.existsByPostIdAndMemberUsername(postId, username);
    }

    @Transactional
    public Long createPost(PostForm form, MultipartFile imageFile, String username, boolean isAdmin) {
        Member member = getMemberByUsername(username);
        Board board = boardRepository.findBySlugIgnoreCase(form.getBoardSlug())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 게시판입니다."));

        if (board.isAdminOnly() && !isAdmin) {
            throw new AccessDeniedException("'" + board.getName() + "' 게시판은 관리자만 글을 작성할 수 있습니다.");
        }

        String imageUrl = fileStorageService.storeImage(imageFile);
        String originalFileName = null;
        if (imageUrl != null && imageFile != null) {
            fileStorageService.deleteImageOnRollback(imageUrl);
            originalFileName = fileStorageService.sanitizeOriginalFilename(imageFile.getOriginalFilename(), imageUrl);
        }

        Post post = Post.builder()
                .board(board)
                .member(member)
                .title(form.getTitle())
                .content(form.getContent())
                .imageUrl(imageUrl)
                .originalFileName(originalFileName)
                .build();

        List<Tag> resolvedTags = resolveTags(form.getTagsInput());
        post.updateTags(resolvedTags);

        return postRepository.save(post).getId();
    }

    @Transactional
    public void updatePost(Long id, PostForm form, MultipartFile imageFile, boolean removeImage, String username, boolean isAdmin) {
        Post post = findById(id);
        validatePostOwner(post, username);

        Board board = boardRepository.findBySlugIgnoreCase(form.getBoardSlug())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 게시판입니다."));

        if (board.isAdminOnly() && !isAdmin) {
            throw new AccessDeniedException("'" + board.getName() + "' 게시판으로 게시글을 이동할 권한이 없습니다.");
        }

        String oldImageUrl = post.getImageUrl();
        boolean hasNewImage = imageFile != null && !imageFile.isEmpty();

        if (hasNewImage) {
            String newImageUrl = fileStorageService.storeImage(imageFile);
            fileStorageService.deleteImageOnRollback(newImageUrl);
            String safeName = fileStorageService.sanitizeOriginalFilename(imageFile.getOriginalFilename(), newImageUrl);
            post.updateImage(newImageUrl, safeName);
            if (oldImageUrl != null) {
                fileStorageService.deleteImageAfterCommit(oldImageUrl);
            }
        } else if (removeImage && oldImageUrl != null) {
            post.removeImage();
            fileStorageService.deleteImageAfterCommit(oldImageUrl);
        }

        post.update(board, form.getTitle(), form.getContent());
        post.updateTags(resolveTags(form.getTagsInput()));
    }

    @Transactional
    public void deletePost(Long id, String username, boolean isAdmin) {
        Post post = findById(id);
        boolean isOwner = post.getMember().getUsername().equals(username);
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("본인이 작성한 게시글만 삭제할 수 있습니다.");
        }
        if (post.getImageUrl() != null) {
            fileStorageService.deleteImageAfterCommit(post.getImageUrl());
        }
        String ownerUsername = post.getMember().getUsername();
        String boardSlug = post.getBoard().getSlug();
        postRepository.delete(post);
        if (!isOwner) {
            log.info("[AUDIT] action=POST_DELETE actor={} postId={} owner={} board={}",
                    username, id, ownerUsername, boardSlug);
        }
    }

    @Transactional
    public boolean toggleLike(Long postId, String username) {
        Post post = findById(postId);
        Member member = getMemberByUsername(username);

        Optional<PostLike> existingLike = postLikeRepository.findByPostIdAndMemberId(postId, member.getId());
        if (existingLike.isPresent()) {
            postLikeRepository.delete(existingLike.get());
            post.decreaseLikeCount();
            return false;
        } else {
            postLikeRepository.save(PostLike.builder()
                    .post(post)
                    .member(member)
                    .build());
            post.increaseLikeCount();
            return true;
        }
    }

    @Transactional
    public void addComment(Long postId, CommentForm form, String username) {
        Post post = findById(postId);
        Member member = getMemberByUsername(username);
        Comment comment = Comment.builder()
                .post(post)
                .member(member)
                .content(form.getContent())
                .build();
        commentRepository.save(comment);
    }

    @Transactional
    public void deleteComment(Long postId, Long commentId, String username, boolean isAdmin) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 댓글입니다. id=" + commentId));
        if (postId != null && !comment.getPost().getId().equals(postId)) {
            throw new ResourceNotFoundException("해당 게시글에 속한 댓글이 아닙니다.");
        }
        boolean isOwner = comment.getMember().getUsername().equals(username);
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("본인이 작성한 댓글만 삭제할 수 있습니다.");
        }
        String ownerUsername = comment.getMember().getUsername();
        Long targetPostId = comment.getPost().getId();
        commentRepository.delete(comment);
        if (!isOwner) {
            log.info("[AUDIT] action=COMMENT_DELETE actor={} commentId={} postId={} owner={}",
                    username, commentId, targetPostId, ownerUsername);
        }
    }

    public void validatePostOwner(Post post, String username) {
        if (!post.getMember().getUsername().equals(username)) {
            throw new AccessDeniedException("본인이 작성한 게시글만 수정하거나 삭제할 수 있습니다.");
        }
    }

    private List<Tag> resolveTags(String tagsInput) {
        if (tagsInput == null || tagsInput.isBlank()) {
            return List.of();
        }

        Map<String, String> uniqueTagNames = new LinkedHashMap<>();
        String[] tokens = tagsInput.split("[,\\s#]+");
        for (String token : tokens) {
            String cleaned = normalizeSingleTag(token);
            if (!cleaned.isEmpty()) {
                uniqueTagNames.putIfAbsent(cleaned.toLowerCase(), cleaned);
                if (uniqueTagNames.size() >= MAX_TAGS_PER_POST) {
                    break;
                }
            }
        }

        List<Tag> result = new ArrayList<>();
        for (String tagName : uniqueTagNames.values()) {
            Tag tag = tagRepository.findByNameIgnoreCase(tagName)
                    .orElseGet(() -> tagRepository.save(Tag.builder().name(tagName).build()));
            result.add(tag);
        }
        return result;
    }

    private String normalizeSingleTag(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.trim().replaceAll("^#+", "");
        if (cleaned.length() > 25) {
            cleaned = cleaned.substring(0, 25);
        }
        return cleaned;
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private Member getMemberByUsername(String username) {
        return memberRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("회원 정보를 찾을 수 없습니다."));
    }
}
