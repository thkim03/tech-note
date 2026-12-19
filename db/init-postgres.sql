-- PostgreSQL 슈퍼유저(postgres) 계정으로 실행하세요.
-- 예시: psql -U postgres -f db/init-postgres.sql

CREATE USER board_user WITH PASSWORD 'boardpass1234';

CREATE DATABASE board_db
    WITH OWNER = board_user
         ENCODING = 'UTF8'
         TEMPLATE = template0;

\connect board_db

-- PostgreSQL 15 이상에서는 public 스키마 CREATE 권한을 명시적으로 부여해야 함
GRANT ALL PRIVILEGES ON DATABASE board_db TO board_user;
GRANT USAGE, CREATE ON SCHEMA public TO board_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO board_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO board_user;
