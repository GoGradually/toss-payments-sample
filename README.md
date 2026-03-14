# Toss Payments Sample

`Spring Boot + React(Vite)`로 만든 토스페이먼츠 결제 흐름 샘플입니다. 저장소를 내려받은 뒤 바로 로컬에서 실행할 수 있고, 최소한의 수동 배포 형태로도 검증할 수 있습니다.

이 프로젝트는 학습과 흐름 검증용 샘플입니다.

- 주문 데이터는 코드에 하드코딩된 3개의 샘플 주문을 사용합니다.
- 결제 세션은 `H2` 메모리 DB에 저장되므로 서버를 재시작하면 초기화됩니다.
- Docker, reverse proxy, TLS, systemd, 클라우드 배포 템플릿은 포함되어 있지 않습니다.

아래 예시는 `bash/zsh` 기준입니다. Windows에서는 `./gradlew` 대신 `gradlew.bat`를 사용하고, 환경변수 문법만 PowerShell 방식으로 바꿔서 실행하면 됩니다.

## 이 저장소로 할 수 있는 것

- 체크아웃 화면에서 결제 가능한 주문 목록 조회
- 결제 세션 생성
- 토스 결제위젯 호출
- `/success` 리다이렉트 후 결제 승인 API 호출
- `/fail` 리다이렉트 후 실패 정보 기록

## 실행 구조

| 구성 요소 | 기본 주소 | 역할 |
| --- | --- | --- |
| 백엔드 | `http://localhost:8080` | 결제 세션 생성, 승인, 실패 기록, 상태 조회 |
| 프론트엔드 | `http://localhost:5173` | 체크아웃 화면, 결제위젯 호출, success/fail 페이지 |
| 성공 리다이렉트 | `{TOSS_PAYMENTS_FRONTEND_BASE_URL}/success` | 결제 성공 후 프론트 페이지 복귀 |
| 실패 리다이렉트 | `{TOSS_PAYMENTS_FRONTEND_BASE_URL}/fail` | 결제 실패 후 프론트 페이지 복귀 |

결제 흐름은 다음 순서로 동작합니다.

1. 프론트가 `/api/payments/available-orders`로 샘플 주문 목록을 조회합니다.
2. 사용자가 주문을 고르고 `/api/payments/start`로 결제 세션을 만듭니다.
3. 토스 결제위젯이 열리고 결제를 진행합니다.
4. 토스가 프론트의 `/success` 또는 `/fail`로 리다이렉트합니다.
5. 프론트가 백엔드 `/api/payments/confirm` 또는 `/api/payments/fail`을 호출해 최종 상태를 기록합니다.

## 준비물

- `JDK 21`
- `Node.js`와 `npm`
- 인터넷 연결

인터넷 연결이 필요한 이유는 두 가지입니다.

- 프론트가 `https://js.tosspayments.com/v2/standard`에서 토스 결제위젯 스크립트를 불러옵니다.
- 백엔드가 `https://api.tosspayments.com`으로 결제 승인 요청을 보냅니다.

## 샘플 주문

앱을 실행하면 "스냅샷으로 저장되어 있다고 가정하는" 아래 3개의 주문이 표시됩니다.

| orderId | 주문명 | 고객명 | 금액 |
| --- | --- | --- | --- |
| `order-book-1001` | Payments Handbook | 홍길동 | `42,000원` |
| `order-mug-1002` | Checkout Mug | 김결제 | `18,000원` |
| `order-gift-1003` | Signature T-Shirt | 박토스 | `29,000원` |

## 빠르게 로컬에서 실행하기

기본 설정에는 토스 문서용 테스트 키가 들어 있으므로, 로컬 실행만 할 때는 환경변수를 따로 넣지 않아도 됩니다.

터미널 1에서 백엔드를 실행합니다.

```bash
./gradlew bootRun
```

터미널 2에서 프론트를 실행합니다.

```bash
cd frontend
npm ci
npm run dev
```

브라우저에서 아래 주소를 엽니다.

```text
http://localhost:5173
```

결제창이 열리면 실제 테스트 결제 수단 정보는 토스페이먼츠 공식 문서의 최신 테스트 결제 가이드를 사용하세요.

## 환경변수 (필수는 아님, 만약 실행 불가 시 확인)

### 백엔드

| 변수명 | 기본값 | 설명 |
| --- | --- | --- |
| `TOSS_PAYMENTS_CLIENT_KEY` | 토스 문서용 테스트 키 | 결제위젯 초기화에 쓰는 클라이언트 키 |
| `TOSS_PAYMENTS_SECRET_KEY` | 토스 문서용 테스트 키 | 결제 승인 API 호출에 쓰는 시크릿 키 |
| `TOSS_PAYMENTS_FRONTEND_BASE_URL` | `http://localhost:5173` | success/fail 리다이렉트 URL과 CORS 허용 Origin을 결정 |
| `TOSS_PAYMENTS_API_BASE_URL` | `https://api.tosspayments.com` | 토스 API 기본 주소. 특별한 프록시나 목 서버가 아니면 변경하지 않음 |

중요한 점은 `TOSS_PAYMENTS_FRONTEND_BASE_URL`입니다.

- 이 값은 실제 프론트가 열리는 주소와 정확히 같아야 합니다.
- CORS 허용 Origin도 이 값으로 결정됩니다.
- 토스 리다이렉트 URL도 이 값 기준으로 `/success`, `/fail`이 만들어집니다.

### 프론트엔드

| 변수명 | 기본값 | 설명 |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080` | 프론트가 호출할 백엔드 API 주소 |

주의할 점은 `VITE_API_BASE_URL`이 프론트 빌드 시점에 반영된다는 점입니다. 운영 또는 서버 배포용 프론트를 빌드할 때는 반드시 실제 백엔드 주소로 지정해서 다시 빌드하세요.

## 로컬 실행 확인 방법

백엔드가 정상 기동되면 로그에 아래 문구가 보입니다.

```text
Tomcat started on port 8080
```

주문 목록 API도 바로 확인할 수 있습니다.

```bash
curl http://localhost:8080/api/payments/available-orders
```

응답 예시는 아래와 비슷합니다.

```json
[
  {
    "orderId": "order-book-1001",
    "orderName": "Payments Handbook",
    "customerName": "홍길동",
    "amount": 42000,
    "paymentAllowed": true
  }
]
```

브라우저에서는 아래 항목을 확인하면 됩니다.

- 체크아웃 화면에 샘플 주문 3개가 보이는지
- `결제 세션 시작` 버튼이 동작하는지
- 결제 성공 시 `/success` 페이지로 돌아오는지
- 결제 실패 또는 취소 시 `/fail` 페이지로 돌아오는지

디버깅용으로 H2 콘솔도 열 수 있습니다.

- 주소: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:toss-payments-sample`
- Username: `sa`
- Password: 비워둠

## 빌드 후 배포 형태로 로컬 검증하기

개발 서버가 아니라 실제 빌드 산출물로 한 번 띄워보고 싶다면 아래 순서로 실행하면 됩니다.

백엔드 JAR를 만듭니다.

```bash
./gradlew bootJar
```

생성되는 실행 파일은 아래 경로입니다.

```text
build/libs/toss-payments-sample-0.0.1-SNAPSHOT.jar
```

프론트를 빌드합니다.

```bash
cd frontend
npm ci
VITE_API_BASE_URL=http://localhost:8080 npm run build
```

프로젝트 루트로 돌아와서 백엔드를 실행합니다. 이때 프론트 주소를 `5173`이 아니라 빌드 산출물을 띄울 주소로 바꿔야 합니다.

```bash
cd ..
TOSS_PAYMENTS_FRONTEND_BASE_URL=http://localhost:4173 \
java -jar build/libs/toss-payments-sample-0.0.1-SNAPSHOT.jar
```

다른 터미널에서 프론트 빌드 결과물을 띄웁니다.

```bash
cd frontend
npm run preview -- --host 0.0.0.0 --port 4173
```

이제 브라우저에서 아래 주소를 엽니다.

```text
http://localhost:4173
```

`vite preview`는 운영용 웹서버가 아니라 빌드 결과를 빠르게 검증하기 위한 방법입니다. 실제 서비스 배포에서는 `frontend/dist`를 별도의 정적 파일 서버로 배포하세요.

## 서버에 수동 배포할 때 체크리스트

이 저장소만으로도 수동 배포는 가능합니다. 다만, 정적 파일 서버와 백엔드 프로세스 관리는 직접 준비해야 합니다.

1. 백엔드 JAR를 빌드합니다.
2. 프론트를 실제 API 주소로 다시 빌드합니다.
3. 서버에 `build/libs/toss-payments-sample-0.0.1-SNAPSHOT.jar`와 `frontend/dist`를 올립니다.
4. 백엔드는 환경변수를 넣어서 실행합니다.
5. `frontend/dist`는 정적 파일 서버에서 서비스합니다.

예시는 아래와 같습니다.

프론트 빌드:

```bash
cd frontend
VITE_API_BASE_URL=https://api.example.com npm run build
```

백엔드 실행:

```bash
TOSS_PAYMENTS_CLIENT_KEY=your_client_key \
TOSS_PAYMENTS_SECRET_KEY=your_secret_key \
TOSS_PAYMENTS_FRONTEND_BASE_URL=https://checkout.example.com \
java -jar toss-payments-sample-0.0.1-SNAPSHOT.jar
```

배포 시 반드시 지켜야 할 규칙은 아래와 같습니다.

- 프론트 실제 주소와 `TOSS_PAYMENTS_FRONTEND_BASE_URL`은 완전히 일치해야 합니다.
- 프론트를 빌드할 때 넣은 `VITE_API_BASE_URL`은 실제 백엔드 공개 주소여야 합니다.
- 공개 인터넷에 노출할 계획이면 HTTPS를 직접 구성하세요.
- 이 저장소에는 Nginx, Caddy, Docker Compose, systemd 서비스 파일이 없습니다.

## 테스트와 빌드

백엔드 테스트:

```bash
./gradlew test
```

백엔드 실행 JAR 생성:

```bash
./gradlew bootJar
```

프론트 테스트:

```bash
cd frontend
npm test
```

프론트 프로덕션 빌드:

```bash
cd frontend
npm run build
```

## 자주 막히는 지점

### 1. success/fail 리다이렉트가 틀어진다

대부분 `TOSS_PAYMENTS_FRONTEND_BASE_URL`이 실제 프론트 주소와 다를 때 발생합니다. 포트까지 포함해서 정확히 맞추세요.

### 2. 프론트가 잘못된 백엔드를 호출한다

대부분 `VITE_API_BASE_URL`을 지정하지 않고 빌드했을 때 발생합니다. 프론트는 실제 백엔드 주소를 넣어서 다시 빌드해야 합니다.

### 3. 서버를 재시작하니 결제 상태가 사라진다

정상 동작입니다. 이 샘플은 `H2` 메모리 DB를 사용하므로 재시작 시 결제 세션이 초기화됩니다.

### 4. 결제위젯이 열리지 않거나 승인에 실패한다

인터넷 연결이 필요합니다. 프론트는 토스 스크립트를 외부에서 내려받고, 백엔드는 토스 승인 API에 접근해야 합니다.

## 현재 샘플의 한계

- 주문 모듈은 메모리 기반 샘플 구현입니다.
- 결제 데이터 저장소는 영속 DB가 아니라 `H2` 메모리 DB입니다.
- 운영 배포 자동화 자산은 없습니다.
- 실서비스에 바로 쓰기보다, 토스 결제 흐름과 프론트-백엔드 연동 구조를 확인하는 용도로 적합합니다.
