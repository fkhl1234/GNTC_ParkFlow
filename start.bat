@echo off
setlocal
chcp 65001 >nul

set "ROOT_DIR=%~dp0"
set "BACKEND_DIR=%ROOT_DIR%backend"
set "FRONTEND_DIR=%ROOT_DIR%frontend"

where java >nul 2>&1 || (
  echo 오류: Java 17 이상을 설치해주세요.
  pause
  exit /b 1
)
where mvn >nul 2>&1 || (
  echo 오류: Maven을 설치해주세요.
  pause
  exit /b 1
)
where npm >nul 2>&1 || (
  echo 오류: Node.js와 npm을 설치해주세요.
  pause
  exit /b 1
)

if not exist "%FRONTEND_DIR%\node_modules" (
  echo [1/3] 프론트엔드 패키지를 설치합니다...
  pushd "%FRONTEND_DIR%"
  call npm install || (
    popd
    pause
    exit /b 1
  )
  popd
) else (
  echo [1/3] 프론트엔드 패키지가 준비되어 있습니다.
)

echo [2/3] Spring Boot 서버를 시작합니다...
start "주차장 백엔드" cmd /k "cd /d ""%BACKEND_DIR%"" && mvn spring-boot:run"

echo [3/3] Vue 개발 서버를 시작합니다...
start "주차장 프론트엔드" cmd /k "cd /d ""%FRONTEND_DIR%"" && npm run dev -- --host 0.0.0.0"

echo.
echo 주차 현황판: http://localhost:5173
echo 서버 종료 시 열린 백엔드와 프론트엔드 창을 닫아주세요.
timeout /t 4 /nobreak >nul
start "" "http://localhost:5173"

endlocal
