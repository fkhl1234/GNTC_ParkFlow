# GNTC ParkFlow

Vue 3와 Spring Boot로 만든 실시간 주차 현황 대시보드입니다.

## 실행

### 한 번에 실행

macOS/Linux:

```bash
./start.sh
```

Windows에서는 `start.bat`을 더블클릭합니다.

### 각각 실행

터미널 두 개에서 각각 실행합니다.

```bash
cd backend
mvn spring-boot:run
```

```bash
cd frontend
npm install
npm run dev
```

브라우저에서 `http://localhost:5173`을 엽니다. 개발 모드에서는 Vite가 `/api` 요청을 Spring Boot(`8080`)로 전달합니다.

## 관리자 로그인

- 기본 아이디: `admin`
- 기본 비밀번호: `parking1234`

실제 운영 시에는 반드시 환경변수 `PARKING_ADMIN_USERNAME`, `PARKING_ADMIN_PASSWORD`를 설정해 기본 계정을 변경하세요.

## API

- `GET /api/parking-lots` — 전체 주차장 현황
- `PATCH /api/parking-lots/{id}` — `{ "occupied": 30 }` 형태로 사용 중인 자리 변경
- `POST /api/parking-lots/simulate` — 데모용 임의 현황 생성
- `POST /api/auth/login` — 관리자 로그인
- `POST /api/auth/logout` — 관리자 로그아웃
