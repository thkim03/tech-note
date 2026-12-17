package kr.thkim.technote.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true, length = 30)
    private String nickname;

    @Column(unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String role = "ROLE_USER";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MemberStatus status = MemberStatus.ACTIVE;

    @Column(length = 255)
    private String suspendReason;

    @Column(nullable = false)
    @Builder.Default
    private int passwordVersion = 0;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.role == null || this.role.isBlank()) {
            this.role = "ROLE_USER";
        }
        if (this.status == null) {
            this.status = MemberStatus.ACTIVE;
        }
    }

    public boolean isAdmin() {
        return "ROLE_ADMIN".equals(this.role);
    }

    public boolean isActive() {
        return this.status == MemberStatus.ACTIVE;
    }

    public boolean isSuspended() {
        return this.status == MemberStatus.SUSPENDED;
    }

    public void updateProfile(String nickname, String email) {
        this.nickname = nickname;
        this.email = email;
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
        this.passwordVersion++;
    }

    public void changeRole(String role) {
        this.role = role;
    }

    public void suspend(String reason) {
        this.status = MemberStatus.SUSPENDED;
        this.suspendReason = (reason == null || reason.isBlank()) ? "관리자 직권 이용 정지" : reason.trim();
    }

    public void activate() {
        this.status = MemberStatus.ACTIVE;
        this.suspendReason = null;
    }

    public void recordLogin() {
        this.lastLoginAt = LocalDateTime.now();
    }
}
