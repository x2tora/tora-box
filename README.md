<div align="center">
  <img src="assets/icon.png" alt="ToraBox" width="88" height="88" />

  <h1>토라박스 (ToraBox)</h1>
  <p>대한민국 모든 택배사 지원 · 송장 자동 추측 · 물품명과 보낸이를 한곳에서 조회하는 안드로이드 앱</p>

  <p>
    <a href="https://github.com/x2tora/tora-box/releases/latest">
      <img src="https://img.shields.io/badge/Download_for_Android-Latest_Release-38BDF8?style=for-the-badge&logo=android&logoColor=white" alt="최신 버전 다운로드" />
    </a>
  </p>

  <p>
    <a href="https://github.com/x2tora/tora-box/releases/latest">
      <img src="https://img.shields.io/github/v/release/x2tora/tora-box?style=flat-square&label=Version&color=3b82f6" alt="Latest Version" />
    </a>
    <a href="https://github.com/x2tora/tora-box/releases">
      <img src="https://img.shields.io/github/downloads/x2tora/tora-box/total?style=flat-square&label=Downloads&color=64748b" alt="Total Downloads" />
    </a>
  </p>

  <p>
    <a href="https://github.com/x2tora/tora-box/releases">모든 릴리즈</a>
    &nbsp;·&nbsp;
    <a href="https://github.com/x2tora/tora-box/issues">이슈 제보</a>
  </p>
</div>

---

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| **대한민국 전 택배사 109종 지원** | CJ대한통운, 우체국, 한진, 롯데, 로젠, 쿠팡 CLS, GS25 반값택배, CU 알뜰택배, 세븐일레븐 착한택배, 경동·대신·천일·합동·일양 화물, 당일·새벽배송 및 해외특송(EMS·차이냐오·DHL·FedEx·UPS)까지 폭넓게 지원합니다. |
| **택배사별 맞춤 배송 진행단계** | 공통 상태만 단순 표시하지 않고 각 택배사의 실제 용어(`간선상·하차`, `집중국이동`, `점포접수`, `소터분류`, `배달준비` 등)에 맞춘 전용 스텝퍼를 제공합니다. |
| **스마트 송장번호 추측 · 복수 일괄 등록** | 송장 자릿수, 프리픽스 대역, **롯데·한진 Mod-7 체크섬**, **국제등기 UPU S10 체크디지트** 및 알림톡·문자 키워드를 분석해 후보 택배사와 일치도를 추천하고, 여러 줄 송장번호를 한 번에 파싱해 **선택 일괄 등록**할 수 있습니다. |
| **물품명 · 보낸이 · 기사 연락처 추출** | 택배사 직접 조회 응답에서 **물품명(품목), 수량, 보낸이(송화인), 받는이, 인수자, 배송기사 이름·연락처**를 최대한 추출해 자동으로 채워줍니다. |
| **클립보드·공유 시트·바코드·퀵세팅 타일·알림 자동 수집** | 복사·공유 시트·바코드 스캔·**상태바 퀵세팅 타일(`송장 빠른 등록`)**은 물론, 옵트인 **알림 자동 수집(`NotificationListenerService`)** 으로 카톡·문자·쿠팡·네이버·무신사·지그재그·에이블리·SSG·G마켓·11번가·번개장터·당근·오늘의집·알리·테무 등 **18개 주요 앱** 푸시에서 송장을 실시간 추출해 등록합니다. |
| **풀스택 조회 · 조회 진단 · 관세청 UNI-PASS 통관 · 연계 송장** | 직접 HTTP 조회(일시 오류 자동 재시도)·SweetTracker·`tracker.delivery` 외에도 **SPA 지연 렌더링 대응 숨김 WebView(JS) 폴백**, **미등록·네트워크·타임아웃·보안문자(CAPTCHA) 실패 원인 진단 배너**, **관세청 UNI-PASS 해외직구 통관 연계**, 통관 완료 후 **국내 인계·원운송장·반품운송장 원탭 연결 및 이동**을 지원합니다. |
| **도착 예측 · 이상 감지 인텔리전스** | 과거 배송 이력 기반 도착 예상 안내와 **48시간 정체·오분류·반송·통관보류** 실시간 경고 배지 및 고객센터 전화/웹 조회 바로가기를 제공합니다. |
| **백그라운드 알림 · Android 16 Live Updates · 위젯 3종** | **알림 받을 배송 단계·자동 수집 앱·야간 방해금지 시간대 커스터마이징**, **Android 16 상태바 칩·잠금화면 6단계 Live Updates(`ProgressStyle`)**, **Glance 홈 위젯 3종**, 런처 롱프레스 숏컷을 제공합니다. |
| **독자 디자인 체제 `ToraDS` · 모바일 퍼스트 UX** | 외부 UI 키트를 완전히 제거하고 순수 Compose Foundation 기반 독자 디자인 체제(`ToraDS`)로 전면 개편했습니다. **Wanted Sans** 타이포그래피, **Solar Icons (`Bold Duotone`)** 및 직접 제작한 택배 도메인 듀오톤 아이콘, 배송 경로선(`Route Track` + 단계별 툴팁), 접이식 상단바, MIUIX 스타일 `PullToRefresh`, 쉬머 스켈레톤 로딩, 탄성 오버스크롤, **배경 딤 + 스프링 팝업 메뉴**, **스위치 드래그/썸 스트레치**, **슬라이딩 세그먼트 탭**, **탄성 프레스 스케일**, **AMOLED 순수 블랙(`#000000`) 다크 모드**, **PNG 이미지 카드 · QR 코드 공유**, 숫자 롤링 카운터, 스프링 플로팅 다중 선택 액션바, 원터치 송장번호 복사를 제공합니다. |
| **홈 오늘 도착 브리핑·실시간 검색·정렬·그룹 보기·커스텀 태그** | 배송출발 택배가 있으면 상단 **오늘 도착 브리핑(기사 전화·부재 문구 원탭 복사)**을 제공하며, 물품명·송장·보낸이·**사용자 정의 `#태그`** 실시간 검색, 주의/고정/태그 필터, **`그룹 보기` 상태별 아코디언**, **송장 중복 등록 감지 & 바로 이동**, 커스텀 스와이프, 사진 첨부, **Android Keystore 암호화 & 생체인증 잠금**까지 지원합니다. |
| **보관함 · 월별 캘린더 · 발송처 Top 5 · CSV 내보내기** | 물품명·보낸이·송장번호 통합 검색, **최근 6개월 막대 차트(탭하여 월별 필터)**, **월별 배송 캘린더(날짜별 탭 필터)**, **자주 이용하는 발송처 Top 5**, **CSV 내보내기**, 택배사별 평균 배송 소요 시간·최단 택배사 요약을 제공합니다. |
| **SQLite 로컬 DB · 자동 스냅샷 백업 · 인앱 업데이트** | **ACID SQLite 로컬 데이터베이스(`torabox.db`)**와 기존 JSON 무손실 자동 마이그레이션, **최근 7개 시점 자동 로컬 스냅샷 백업·원클릭 복원**, JSON 파일/클립보드 내보내기·복원, GitHub Releases 인앱 자동 업데이트를 제공합니다. |

## 시작하기

### 1. 설치

1. 상단의 **Download for Android** 버튼 또는 [최신 릴리즈](https://github.com/x2tora/tora-box/releases/latest)에서 기기에 맞는 APK를 내려받아 설치합니다.
2. 별도의 플레이 스토어 서명이 없는 오픈소스 배포본이므로 최초 설치 시 **출처를 알 수 없는 앱 설치 허용** 안내가 나타날 수 있습니다. 허용 후 설치를 진행하세요.

| 파일 이름 | 추천 기기 |
| --- | --- |
| **`torabox-v4.0.0-arm64-v8a.apk`** | 대부분의 최신 안드로이드 스마트폰 (가장 추천) |
| `torabox-v4.0.0-armeabi-v7a.apk` | 구형 32비트 안드로이드 기기 |
| `torabox-v4.0.0-x86_64.apk` / `x86.apk` | 일부 태블릿·크롬북·에뮬레이터 |
| `torabox-v4.0.0-universal.apk` | 기기 사양을 잘 모를 때 (모든 기기 호환 통합본) |

### 2. 권장 초기 설정

1. **설정**에서 테마 모드(**시스템 설정 / 라이트 / 다크**)와 대화면 듀얼 칼럼 보기를 원하는 대로 맞춥니다.
2. **홈** 상단 입력창이나 **문자 분석기**에 송장번호 또는 배송 알림 문자를 붙여넣어 추천 택배사를 확인하고 **조회 및 추가**를 눌러 등록하세요.

## 데이터 처리 및 보안

- 등록된 모든 송장번호, 물품명, 보낸이, 메모 데이터는 별도 중계 서버 없이 기기 내부 저장소에만 보관됩니다.
- 네트워크 통신은 배송 조회 시 선택한 택배사 공식 조회 서버(또는 설정된 보조 조회 엔드포인트)와 앱 내 업데이트 확인(`api.github.com`) 용도로만 사용됩니다.

## 로컬 개발 및 빌드

JDK 21 및 Android SDK(compileSdk 37 / targetSdk 36) 환경에서 빌드할 수 있습니다.

```bash
./gradlew testDebugUnitTest   # 단위 테스트 실행
./gradlew assembleDebug       # 디버그 APK 빌드
./gradlew assembleRelease     # R8 프로덕션 멀티 ABI APK 빌드
```

## 오픈소스 라이선스 및 저작권 표기

- **Solar Icons (`Bold Duotone`)**: Copyright © [480 Design](https://github.com/480-Design/Solar-Icon-Set) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) (토라박스 듀오톤 브랜드 컬러 적용)
- **Wanted Sans**: Copyright © [Wanted Lab, Inc.](https://github.com/wanteddev/wanted-sans) · SIL Open Font License 1.1
- **Jetpack Compose · AndroidX · Kotlin**: Apache License 2.0

## 안내

ToraBox는 독립적인 오픈소스 유틸리티이며, 각 택배사의 개인정보 마스킹 정책 및 발송처 전산 등록 여부에 따라 물품명·보낸이 등 일부 상세 정보 제공 범위가 달라질 수 있습니다.
