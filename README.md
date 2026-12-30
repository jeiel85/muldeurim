<img src="docs/icon.webp" width="112" align="right" alt="물들임 아이콘">

# 물들임 — 천 물들이기 퍼즐

얼룩덜룩한 천을 왼쪽 위 귀퉁이부터 물감에 담가, 온 천을 한 빛깔로 물들이는 퍼즐입니다. 물들인 천은 모음에 남습니다.

**[소개 페이지](https://jeiel85.github.io/muldeurim/)**

| 영어 이름 | 장르 | 기기 | 기술 | 상태 |
|---|---|---|---|---|
| Muldeurim | 천 물들이기 퍼즐 | Android 8.0 이상 | Kotlin · Jetpack Compose | 소스 공개, Play 배포 미정 |

![물들이는 중, 완성, 물가, 모음](docs/screens.jpg)

- 물감 그릇을 누르면 귀퉁이와 이어진 부분이 그 빛깔로 물듭니다. 같은 빛깔의 천에 닿으면 한 덩어리로 이어집니다. 천 위의 빛깔을 직접 눌러도 됩니다.
- 온 천이 한 빛깔이 되면 완성입니다. 시간제한·실패·광고·인터넷이 없고, 담근 횟수만 조용히 셉니다.
- '한 번 되돌리기'로 방금 담근 것을 물리고, 막히면 '한 번 담가 주기'가 가장 넓게 번지는 물감을 골라 줍니다.
- 천 번호가 난수 씨앗이라 누구에게나 같은 천이 나옵니다. 6×6에서 12×12까지 커지고 물감은 네 가지에서 여섯 가지로 늘어납니다. 바탕은 흰 모시·밤 마루·볕 든 마당·물가로 바뀝니다.

패키지 `com.jeiel85.muldeurim`(디버그는 `.debug`), Android 8.0 이상.

## 구조

규칙(`core`, Android 없음)과 화면(`ui`)을 나눴습니다. 화면은 `Dyeing`의 상태를 따라 매 프레임 그리기만 합니다. 화면이 둘뿐이고 상태가 `Dyeing` 하나라 MVC·MVVM의 별도 계층이나 ViewModel은 두지 않았습니다.

| 파일 | 책임 |
| --- | --- |
| `core/Vat` | 천 만들기, 귀퉁이와 이어진 부분 찾기, 한 번 담근 결과, 가장 넓게 번지는 물감 |
| `core/Dyeing` | 한 판의 진행: 담그기, 되돌리기, 완성 판정, 도움, 이어하기 기록 |
| `ui/Draw` | 천·이음선·물감 그릇 그리기, 빛깔 |
| `ui/Sound` | 음과 나무 소리, 울림 그릇 소리 합성 |
| `ui/MainActivity` | 화면, 손동작, 번지는 움직임, 저장 |

## 빌드와 점검

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

푸시하면 GitHub Actions `check`가 단위 테스트를 돌리고, 에뮬레이터에서 `tools/play.py`가 물감 그릇을 누르는 것만으로 첫 천을 끝까지 물들입니다. 화면 사진은 실행 결과의 `screens`에 일주일 남습니다.

## 그림

- 앱 아이콘은 `art/icon-1024.png`(Codex 이미지 생성으로 그린 원본)를 `res/drawable-nodpi/ic_art.webp`로 맞춰 넣은 것입니다. 벡터 `ic_fg.xml`은 테마 아이콘(단색)용으로 남겨 두었습니다.
- 게임 안의 그림은 코드로 그립니다(`ui/Draw.kt`).
