#!/usr/bin/env bash

set -e

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
BACKEND_DIR="$ROOT_DIR/backend"
FRONTEND_DIR="$ROOT_DIR/frontend"

command -v java >/dev/null 2>&1 || { echo "오류: Java 17 이상을 설치해주세요."; exit 1; }
command -v mvn >/dev/null 2>&1 || { echo "오류: Maven을 설치해주세요."; exit 1; }
command -v npm >/dev/null 2>&1 || { echo "오류: Node.js와 npm을 설치해주세요."; exit 1; }

if [ ! -d "$FRONTEND_DIR/node_modules" ]; then
  echo "[1/3] 프론트엔드 패키지를 설치합니다..."
  (cd "$FRONTEND_DIR" && npm install)
else
  echo "[1/3] 프론트엔드 패키지가 준비되어 있습니다."
fi

BACKEND_PID=""
FRONTEND_PID=""

cleanup() {
  echo
  echo "서버를 종료합니다..."
  [ -n "$BACKEND_PID" ] && kill "$BACKEND_PID" 2>/dev/null || true
  [ -n "$FRONTEND_PID" ] && kill "$FRONTEND_PID" 2>/dev/null || true
  wait 2>/dev/null || true
}
trap cleanup EXIT INT TERM

echo "[2/3] Spring Boot 서버를 시작합니다..."
(cd "$BACKEND_DIR" && mvn spring-boot:run) &
BACKEND_PID=$!

echo "[3/3] Vue 개발 서버를 시작합니다..."
(cd "$FRONTEND_DIR" && npm run dev -- --host 0.0.0.0) &
FRONTEND_PID=$!

echo
echo "주차 현황판: http://localhost:5173"
echo "종료하려면 Ctrl+C를 누르세요."
echo

wait "$BACKEND_PID" "$FRONTEND_PID"
