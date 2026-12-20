#!/usr/bin/env bash
set -euo pipefail

# ==========================================================
# TECH-NOTE 배포 스크립트 (Rocky Linux WAS 기준)
# 사용법: ./deploy.sh [옵션: 빌드된_jar_경로]
# ==========================================================

APP_NAME="tech-note"
BASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_DIR="${APP_DIR:-$BASE_DIR}"
BACKUP_DIR="${APP_DIR}/backup"
LOG_FILE="${APP_DIR}/app.log"
PID_FILE="${APP_DIR}/app.pid"
HEALTH_URL="${HEALTH_URL:-http://127.0.0.1:8080/myip/raw}"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"
JAR_NAME="tech-note.jar"
NEW_JAR="${1:-}"

mkdir -p "$BACKUP_DIR"

# 1. 새 JAR 경로 확인 (인자 미지정 시 gradle 빌드)
if [[ -z "$NEW_JAR" ]]; then
    echo "[1/5] Gradle clean bootJar 빌드 중..."
    cd "$BASE_DIR"
    ./gradlew clean bootJar -x test
    NEW_JAR="$(ls -t build/libs/*.jar | grep -v 'plain.jar' | head -n 1)"
fi

if [[ ! -f "$NEW_JAR" ]]; then
    echo "[오류] JAR 파일을 찾을 수 없습니다: $NEW_JAR"
    exit 1
fi
echo "[1/5] 배포 대상 JAR: $NEW_JAR"

# 2. 기존 JAR 백업
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
if [[ -f "${APP_DIR}/${JAR_NAME}" ]]; then
    echo "[2/5] 기존 JAR 백업 -> ${BACKUP_DIR}/${JAR_NAME}.${TIMESTAMP}"
    cp "${APP_DIR}/${JAR_NAME}" "${BACKUP_DIR}/${JAR_NAME}.${TIMESTAMP}"
    # 최근 5개 백업만 유지
    ls -t "${BACKUP_DIR}/${JAR_NAME}."* 2>/dev/null | tail -n +6 | xargs -r rm -f
else
    echo "[2/5] 기존 JAR 없음 (최초 배포)"
fi

# 3. 기존 프로세스 종료 (Graceful)
if [[ -f "$PID_FILE" ]]; then
    OLD_PID="$(cat "$PID_FILE")"
    if kill -0 "$OLD_PID" 2>/dev/null; then
        echo "[3/5] 기존 프로세스(PID: $OLD_PID) 종료 대기 중..."
        kill "$OLD_PID"
        for i in $(seq 1 20); do
            if ! kill -0 "$OLD_PID" 2>/dev/null; then
                break
            fi
            sleep 1
        done
        if kill -0 "$OLD_PID" 2>/dev/null; then
            echo "[경고] 강제 종료(SIGKILL): PID $OLD_PID"
            kill -9 "$OLD_PID"
        fi
    fi
    rm -f "$PID_FILE"
else
    echo "[3/5] 실행 중인 PID 파일 없음"
fi

# 4. 신규 JAR 교체 및 기동
if [[ -f "${APP_DIR}/.env" ]]; then
    echo "[4/5] .env 환경 변수 로드 중: ${APP_DIR}/.env"
    set -a
    # shellcheck disable=SC1091
    source "${APP_DIR}/.env"
    set +a
elif [[ -f "${APP_DIR}/env" ]]; then
    echo "[4/5] [참고] 'env' 파일 감지됨 -> '.env'로 이름 변경을 권장합니다."
    set -a
    # shellcheck disable=SC1091
    source "${APP_DIR}/env"
    set +a
else
    echo "[4/5] [참고] .env 파일이 없습니다. 기본 OS 환경 변수를 사용합니다."
fi

echo "[4/5] 신규 JAR 교체 및 실행 (profile=${PROFILE})..."
cp "$NEW_JAR" "${APP_DIR}/${JAR_NAME}"
nohup java -jar -Dspring.profiles.active="${PROFILE}" "${APP_DIR}/${JAR_NAME}" >> "$LOG_FILE" 2>&1 &
NEW_PID=$!
echo "$NEW_PID" > "$PID_FILE"
echo "       기동 PID: $NEW_PID (로그: $LOG_FILE)"

# 5. 헬스체크 (/myip/raw)
echo "[5/5] 헬스체크 대기 중: $HEALTH_URL"
for i in $(seq 1 30); do
    if curl -fsS --max-time 2 "$HEALTH_URL" >/dev/null 2>&1; then
        echo "[완료] 배포 및 헬스체크 성공! (${i}초 소요)"
        exit 0
    fi
    if ! kill -0 "$NEW_PID" 2>/dev/null; then
        echo "[실패] 프로세스가 비정상 종료되었습니다. 최근 로그:"
        tail -n 30 "$LOG_FILE"
        exit 1
    fi
    sleep 1
done

echo "[실패] 30초 내 헬스체크 응답이 없습니다. 최근 로그:"
tail -n 30 "$LOG_FILE"
echo "롤백 명령 예시: cp ${BACKUP_DIR}/${JAR_NAME}.${TIMESTAMP} ${APP_DIR}/${JAR_NAME}"
exit 1
