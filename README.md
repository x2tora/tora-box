<div align="center">
  <img src="assets/icon.png" alt="ToraBox" width="88" height="88" />

  <h1>토라박스 (ToraBox)</h1>
  <p>대한민국 모든 택배사 지원 · 송장 자동 추측 · 물품명과 보낸이를 한곳에서 조회하는 안드로이드 앱</p>

  <p>
    <a href="https://github.com/x2tora/tora-box/releases/latest">
      <img src="https://img.shields.io/badge/Download_for_Android-Latest_Release-6038FF?style=for-the-badge&logo=android&logoColor=white" alt="최신 버전 다운로드" />
    </a>
  </p>

  <p>
    <a href="https://github.com/x2tora/tora-box/releases/latest">
      <img src="https://img.shields.io/github/v/release/x2tora/tora-box?style=flat-square&label=Version&color=6038FF" alt="Latest Version" />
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
| **대한민국 전 택배사 109종 지원** | CJ대한통운, 우체국, 한진, 롯데, 로젠, 쿠팡 CLS, GS25 반값택배, CU 알뜰택배, 세븐일레븐 착한택배, 경동·대신·천일·합동·일양 화물, 당일·새벽배송 및 해외특송(EMS·차이냐오·DHL·FedEx·UPS)까지 지원하며, 도감에서 **인앱 직접조회 / 통합 API / 웹 조회 / API 키·웹** 지원 범위를 명확히 구분해 표시합니다. |
| **택배사별 맞춤 진행단계 & 티켓형 상세 UI** | 각 택배사의 실제 용어(`간선상·하차`, `집중국이동`, `점포접수`, `소터분류` 등)에 맞춘 전용 스텝퍼와 **티켓 카드 상세 화면(`ShipmentTicketCard`)**을 제공하며, 상세 화면에서 **택배사와 송장번호를 즉시 수정하고 바로 재조회**할 수 있습니다. |
| **스마트 송장번호 추측 · 복수 일괄 등록** | 자릿수, 프리픽스, **롯데·한진 Mod-7 체크섬**, **UPU S10 체크디지트** 및 알림톡·문자 키워드를 분석해 후보 택배사를 추천하고, 여러 줄 송장번호를 한 번에 파싱해 일괄 등록할 수 있습니다. |
| **업그레이드된 오프라인 바코드 · QR 스캐너** | 번들형 오프라인 ML Kit + CameraX 기반으로 **택배 관련 포맷 필터(`CODE_128`/`CODE_39`/`ITF`/`EAN_13`/`CODABAR`/`QR_CODE`), 플래시 유무 조건 노출, 탭-투-포커스, 핀치-투-줌, 갤러리 사진 바코드 스캔**, 오류 배너 및 권한 거부 시 **`앱 설정 열기`** 바로가기를 제공합니다. |
| **클립보드·공유·퀵세팅 타일 2종·알림 자동 수집** | 복사·공유 시트·**퀵세팅 타일 2종(`송장 빠른 등록`, `배송 새로고침`)**은 물론, 옵트인 **알림 자동 수집(`NotificationListenerService`)**으로 18개 주요 앱 푸시에서 송장을 추출해 즉시 등록하거나 **대기 알림**으로 확인 후 등록할 수 있습니다. |
| **풀스택 조회 · 관세청 UNI-PASS · 연계 송장** | 직접 HTTP 조회·SweetTracker·`tracker.delivery`·숨김 WebView(JS) 폴백, 실패 원인 진단 배너, **개인통관고유부호(`^P\d{12}$` 검증 · Keystore AES-GCM 암호화)** 기반 UNI-PASS 통관 연계, 국내 인계·반품·원운송장 연결 이동을 지원합니다. |
| **Iris UI Kit · `#6038FF` 테마 · 다국어 · AMOLED** | **ColorOS 17 스타일 `Iris UI Kit`** 위에 **`#6038FF` 브랜드 컬러**, 라이트/다크/**AMOLED 순수 블랙(`#000000`)**, **가변 폰트(`Wanted Sans Variable`)**, **한국어 / English / 시스템 다국어(i18n)** 전환을 지원합니다. |
| **태블릿 2열 · Master-Detail 분할 화면** | `600dp` 이상 대화면에서 홈/설정 **2열 그리드**와 목록(42%)+상세(58%) **Master-Detail 분할 레이아웃**을 제공합니다. |
| **Glance 홈 위젯 3종 & 스마트 알림** | **라이트/다크/AMOLED 테마 반영, 행별 고유 `Intent` URI, `EXCEPTION` 오류 배지, 최종 동기화 시각, 즉시(expedited) 새로고침**을 지원하는 Glance 위젯 3종과 **권한 회수/비활성 시 자동 정리되는 Android 16 Live Updates**, **배송완료 중복 알림 방지**, **고유 `PendingIntent` 요청 코드**를 적용했습니다. |
| **홈 편의 기능 · 보관함 · 월별 리포트** | 홈 KPI 필터, 오늘 도착 브리핑, **`+N건 더보기` 확장**, **카드별 단건 새로고침 메뉴**, 보관함 날짜별 기록·CSV 내보내기, 월별 리포트 캘린더·6개월 차트를 제공합니다. |
| **WAL SQLite DB · SAF 자동 백업 · 인앱 업데이트** | **WAL 증분 SQLite(`torabox.db`)**, **SAF 폴더 자동 백업(변경 후 10초 디바운스 + 일 1회, 최근 5개 + `latest.json`, 추가/변경/동일 diff 미리보기, 덮어쓰기/병합)**, 로컬 스냅샷 7개 롤링 백업, GitHub Releases 인앱 업데이트를 지원합니다. |

## 시작하기

### 1. 설치

1. 상단의 **Download for Android** 버튼 또는 [최신 릴리즈](https://github.com/x2tora/tora-box/releases/latest)에서 기기에 맞는 APK를 내려받아 설치합니다. (Android 8.0+ / `minSdk 26` 필요, 실시간 글래스 블러는 Android 12+ 지원)
2. 별도의 플레이 스토어 서명이 없는 오픈소스 배포본이므로 최초 설치 시 **출처를 알 수 없는 앱 설치 허용** 안내가 나타날 수 있습니다.

| 파일 이름 | 추천 기기 |
| --- | --- |
| **`torabox-v5.3.0-arm64-v8a.apk`** | 대부분의 최신 안드로이드 스마트폰 (가장 추천) |
| `torabox-v5.3.0-armeabi-v7a.apk` | 구형 32비트 안드로이드 기기 |
| `torabox-v5.3.0-x86_64.apk` / `x86.apk` | 일부 태블릿·크롬북·에뮬레이터 |
| `torabox-v5.3.0-universal.apk` | 기기 사양을 잘 모를 때 (모든 기기 호환 통합본) |

### 2. 권장 초기 설정

1. **설정**에서 **테마 모드(시스템/라이트/다크)**, **AMOLED 순수 블랙**, **앱 언어(시스템/한국어/English)**, **대화면 듀얼 칼럼 보기**를 맞춥니다.
2. 필요 시 **SAF 폴더 자동 백업**을 연결하고 **개인통관고유부호(PCCC)** 또는 **알림 자동 수집**을 활성화합니다.

## 데이터 처리 및 보안

- 등록된 모든 송장번호, 물품명, 보낸이, 메모 데이터는 별도 중계 서버 없이 기기 내부 저장소(`torabox.db`)에만 보관되며, 민감 키는 Android Keystore(AES-GCM)로 암호화됩니다.
- 네트워크 통신은 배송 조회 시 선택한 택배사 공식 서버(또는 설정된 보조 엔드포인트)와 업데이트 확인(`api.github.com`) 용도로만 사용됩니다.

## 로컬 개발 및 빌드

JDK 21 및 Android SDK(compileSdk 37 / targetSdk 36 / minSdk 26) 환경에서 빌드할 수 있습니다.

```bash
./gradlew testDebugUnitTest   # 단위 테스트 실행
./gradlew assembleDebug       # 디버그 APK 빌드
./gradlew assembleRelease     # R8 프로덕션 멀티 ABI APK 빌드
```

## 오픈소스 라이선스 및 저작권 표기

- **Iris UI Kit (ColorOS 17 style)**: Copyright © 2026 [Markus-Q](https://github.com/Markus-Q/ColorOS-17-Jetpack-Compose) · Apache License 2.0 (ColorOS 및 OnePlus는 해당 소유자의 상표입니다)
- **Solar Icons (`Bold Duotone`)**: Copyright © [480 Design](https://github.com/480-Design/Solar-Icon-Set) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- **Wanted Sans**: Copyright © [Wanted Lab, Inc.](https://github.com/wanteddev/wanted-sans) · SIL Open Font License 1.1
- **Jetpack Compose · AndroidX · Kotlin · CameraX · ML Kit · Glance**: Apache License 2.0 / Google ML Kit Terms

## 안내

ToraBox는 독립적인 오픈소스 유틸리티이며, 각 택배사의 개인정보 마스킹 정책 및 전산 등록 여부에 따라 물품명·보낸이 등 일부 상세 정보 제공 범위가 달라질 수 있습니다.
