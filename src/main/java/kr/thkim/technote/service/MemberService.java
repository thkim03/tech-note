package kr.thkim.technote.service;

import kr.thkim.technote.domain.*;
import kr.thkim.technote.dto.*;
import kr.thkim.technote.exception.ResourceNotFoundException;
import kr.thkim.technote.repository.CommentRepository;
import kr.thkim.technote.repository.MemberRepository;
import kr.thkim.technote.repository.PostLikeRepository;
import kr.thkim.technote.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private static final int PAGE_SIZE = 5;
    private static final Pattern PASSWORD_POLICY = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)\\S{8,30}$");
    private static final int MAX_SUSPEND_REASON_LENGTH = 255;

    private final MemberRepository memberRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    public Member findById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 회원입니다. id=" + id));
    }

    public Member findByUsername(String username) {
        return memberRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 회원입니다."));
    }

    public MemberStatsDto getMemberStats() {
        return new MemberStatsDto(
                memberRepository.count(),
                memberRepository.countByStatus(MemberStatus.ACTIVE),
                memberRepository.countByStatus(MemberStatus.SUSPENDED),
                memberRepository.countByRole("ROLE_ADMIN")
        );
    }

    public Page<MemberSummaryDto> findMemberSummaries(String keyword,
                                                      String role,
                                                      MemberStatus status,
                                                      int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        String cleanKeyword = keyword == null ? "" : escapeLike(keyword.trim());
        String cleanRole = normalizeRoleFilter(role);

        Page<Member> memberPage = (status == null)
                ? memberRepository.searchMembers(cleanKeyword, cleanRole, pageable)
                : memberRepository.searchMembersByStatus(cleanKeyword, cleanRole, status, pageable);
        return memberPage.map(member -> new MemberSummaryDto(
                member,
                postRepository.countByMemberId(member.getId()),
                commentRepository.countByMemberId(member.getId()),
                postLikeRepository.countByMemberId(member.getId())
        ));
    }

    public MemberSummaryDto getMemberSummary(Long memberId) {
        Member member = findById(memberId);
        return new MemberSummaryDto(
                member,
                postRepository.countByMemberId(memberId),
                commentRepository.countByMemberId(memberId),
                postLikeRepository.countByMemberId(memberId)
        );
    }

    public Page<Post> findMemberPosts(Long memberId, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE);
        return postRepository.findByMemberIdOrderByIdDesc(memberId, pageable);
    }

    public Page<Comment> findMemberComments(Long memberId, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE);
        return commentRepository.findByMemberIdOrderByIdDesc(memberId, pageable);
    }

    @Transactional
    public Long register(SignupForm form) {
        String username = form.getUsername().trim();
        String nickname = form.getNickname().trim();
        String email = normalizeEmail(form.getEmail());

        if (memberRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        }
        if (memberRepository.existsByNickname(nickname)) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }
        if (email != null && memberRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
        if (!form.getPassword().equals(form.getPasswordConfirm())) {
            throw new IllegalArgumentException("비밀번호와 비밀번호 확인이 일치하지 않습니다.");
        }

        Member member = Member.builder()
                .username(username)
                .password(passwordEncoder.encode(form.getPassword()))
                .nickname(nickname)
                .email(email)
                .role("ROLE_USER")
                .status(MemberStatus.ACTIVE)
                .build();

        return memberRepository.save(member).getId();
    }

    @Transactional
    public Long createByAdmin(AdminMemberCreateForm form) {
        String username = form.getUsername().trim();
        String nickname = form.getNickname().trim();
        String email = normalizeEmail(form.getEmail());
        String role = validateRole(form.getRole());

        if (memberRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        }
        if (memberRepository.existsByNickname(nickname)) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }
        if (email != null && memberRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }

        Member member = Member.builder()
                .username(username)
                .nickname(nickname)
                .email(email)
                .password(passwordEncoder.encode(form.getPassword()))
                .role(role)
                .status(MemberStatus.ACTIVE)
                .build();

        return memberRepository.save(member).getId();
    }

    @Transactional
    public Member updateProfile(String username, ProfileUpdateForm form) {
        Member member = findByUsername(username);
        String nickname = form.getNickname().trim();
        String email = normalizeEmail(form.getEmail());

        if (memberRepository.existsByNicknameAndIdNot(nickname, member.getId())) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }
        if (email != null && memberRepository.existsByEmailIgnoreCaseAndIdNot(email, member.getId())) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }

        member.updateProfile(nickname, email);
        return member;
    }

    @Transactional
    public void changeOwnPassword(String username, PasswordChangeForm form) {
        Member member = findByUsername(username);
        if (!passwordEncoder.matches(form.getCurrentPassword(), member.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
        }
        if (!form.getNewPassword().equals(form.getNewPasswordConfirm())) {
            throw new IllegalArgumentException("새 비밀번호와 비밀번호 확인이 일치하지 않습니다.");
        }
        if (passwordEncoder.matches(form.getNewPassword(), member.getPassword())) {
            throw new IllegalArgumentException("새 비밀번호는 현재 비밀번호와 다르게 설정해주세요.");
        }
        member.changePassword(passwordEncoder.encode(form.getNewPassword()));
    }

    @Transactional
    public void withdraw(String username, String currentPassword) {
        Member member = findByUsername(username);
        if (!passwordEncoder.matches(currentPassword, member.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
        }
        if (member.isAdmin() && member.isActive()
                && memberRepository.countByRoleAndStatus("ROLE_ADMIN", MemberStatus.ACTIVE) <= 1) {
            throw new IllegalStateException("마지막 활성 관리자는 탈퇴할 수 없습니다. 다른 회원에게 관리자 권한을 먼저 부여해주세요.");
        }
        deleteMemberAndRelatedData(member);
    }

    @Transactional
    public void changeRole(Long targetMemberId, String newRole, String currentAdminUsername) {
        Member target = findById(targetMemberId);
        String validatedRole = validateRole(newRole);

        if (target.getRole().equals(validatedRole)) {
            return;
        }
        if (target.getUsername().equals(currentAdminUsername) && !"ROLE_ADMIN".equals(validatedRole)) {
            throw new IllegalStateException("본인 계정의 관리자 권한은 해제할 수 없습니다.");
        }
        if (target.isAdmin() && target.isActive() && !"ROLE_ADMIN".equals(validatedRole)
                && memberRepository.countByRoleAndStatus("ROLE_ADMIN", MemberStatus.ACTIVE) <= 1) {
            throw new IllegalStateException("최소 1명의 활성 관리자가 유지되어야 합니다.");
        }

        target.changeRole(validatedRole);
    }

    @Transactional
    public void changeStatus(Long targetMemberId, MemberStatus newStatus, String reason, String currentAdminUsername) {
        Member target = findById(targetMemberId);
        if (newStatus == null) {
            throw new IllegalArgumentException("변경할 계정 상태를 선택해주세요.");
        }
        if (newStatus == MemberStatus.SUSPENDED) {
            if (target.getUsername().equals(currentAdminUsername)) {
                throw new IllegalStateException("본인 계정은 정지할 수 없습니다.");
            }
            if (target.isAdmin() && target.isActive()
                    && memberRepository.countByRoleAndStatus("ROLE_ADMIN", MemberStatus.ACTIVE) <= 1) {
                throw new IllegalStateException("마지막 활성 관리자는 정지할 수 없습니다.");
            }
            String trimmedReason = reason == null ? "" : reason.trim();
            if (trimmedReason.length() > MAX_SUSPEND_REASON_LENGTH) {
                throw new IllegalArgumentException("정지 사유는 " + MAX_SUSPEND_REASON_LENGTH + "자 이하로 입력해주세요.");
            }
            target.suspend(trimmedReason);
        } else {
            target.activate();
        }
    }

    @Transactional
    public void resetPasswordByAdmin(Long targetMemberId, String newPassword) {
        if (newPassword == null || !PASSWORD_POLICY.matcher(newPassword).matches()) {
            throw new IllegalArgumentException("새 비밀번호는 공백 없이 8~30자의 영문과 숫자를 모두 포함해야 합니다.");
        }
        Member target = findById(targetMemberId);
        target.changePassword(passwordEncoder.encode(newPassword));
    }

    @Transactional
    public void deleteByAdmin(Long targetMemberId, String currentAdminUsername) {
        Member target = findById(targetMemberId);
        if (target.getUsername().equals(currentAdminUsername)) {
            throw new IllegalStateException("본인 계정은 관리자 페이지에서 삭제할 수 없습니다. 마이페이지의 회원 탈퇴를 이용해주세요.");
        }
        if (target.isAdmin() && target.isActive()
                && memberRepository.countByRoleAndStatus("ROLE_ADMIN", MemberStatus.ACTIVE) <= 1) {
            throw new IllegalStateException("마지막 활성 관리자는 삭제할 수 없습니다.");
        }
        deleteMemberAndRelatedData(target);
    }

    @Transactional
    public void recordLastLogin(String username) {
        memberRepository.findByUsername(username).ifPresent(Member::recordLogin);
    }

    private void deleteMemberAndRelatedData(Member member) {
        Long memberId = member.getId();

        // 1. 해당 회원이 작성한 게시글(및 첨부 이미지, 해당 글의 댓글/추천/태그) 삭제
        List<Post> authoredPosts = postRepository.findByMemberId(memberId);
        for (Post post : authoredPosts) {
            if (post.getImageUrl() != null) {
                fileStorageService.deleteImageAfterCommit(post.getImageUrl());
            }
        }
        postRepository.deleteAll(authoredPosts);
        postRepository.flush();

        // 2. 타인의 게시글에 남긴 댓글 삭제
        List<Comment> remainingComments = commentRepository.findByMemberId(memberId);
        commentRepository.deleteAll(remainingComments);
        commentRepository.flush();

        // 3. 타인의 게시글에 누른 추천 이력 삭제 및 추천 수 차감
        List<PostLike> remainingLikes = postLikeRepository.findByMemberId(memberId);
        for (PostLike like : remainingLikes) {
            like.getPost().decreaseLikeCount();
        }
        postLikeRepository.deleteAll(remainingLikes);
        postLikeRepository.flush();

        // 4. 회원 엔티티 삭제
        memberRepository.delete(member);
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }

    private String normalizeRoleFilter(String role) {
        if (role == null || role.isBlank()) {
            return "";
        }
        return ("ROLE_ADMIN".equals(role) || "ROLE_USER".equals(role)) ? role : "";
    }

    private String validateRole(String role) {
        if (!"ROLE_USER".equals(role) && !"ROLE_ADMIN".equals(role)) {
            throw new IllegalArgumentException("허용되지 않은 권한 값입니다.");
        }
        return role;
    }
}
