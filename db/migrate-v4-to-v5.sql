-- 기존 PostgreSQL DB(v4)를 v5 보안 패치 버전으로 업그레이드할 때 1회 실행하세요.
-- 신규 빈 DB에는 ddl-auto=update 로 자동 생성되므로 실행할 필요가 없습니다.

ALTER TABLE members
    ADD COLUMN IF NOT EXISTS password_version INTEGER NOT NULL DEFAULT 0;
