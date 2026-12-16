# 요트 다이스 · 혼자 최고점 도전

처음에는 **주사위 굴리기 → 한 개 고정 → 다시 굴리기 → 고정한 눈과 같은 숫자 칸 선택 → 기록하기**를 해 보세요. 고정한 눈이 그대로인지, 해당 숫자만 합산되는지, 다음 라운드에서 고정이 풀렸는지 확인합니다.

## Android Studio로 열기

1. [Android Studio](https://developer.android.com/studio)를 설치하고 첫 실행 설정을 마칩니다. SDK Manager에서 Android SDK Platform 35와 Android SDK Build-Tools 35.0.0을 설치합니다.
2. 시작 화면에서 **Open**을 누르고 이 파일과 `settings.gradle.kts`가 함께 있는 **YachtDice** 폴더를 엽니다. 이미 다른 프로젝트를 열었다면 **File → Open**을 씁니다.
3. Gradle 동기화가 끝나기까지 기다립니다. 처음에는 인터넷 연결이 필요합니다. Gradle JDK는 JDK 17을 권장합니다. 이 PC의 프로젝트는 전용 JDK 17을 사용하도록 설정했습니다. 내장 JDK 25로 변경하면 Gradle 8.11.1과 호환되지 않습니다.
4. **Device Manager → Create Virtual Device**에서 휴대폰과 API 35 시스템 이미지를 선택해 가상 기기를 만듭니다. 이미 만들어 둔 Medium Phone API 37.0이나 Android 8.0 이상 실기기도 가능합니다.
5. 상단 실행 대상에서 `app`과 기기를 선택한 뒤 ▶ Run을 누릅니다. [공식 실행 안내](https://developer.android.com/studio/run?hl=ko)
6. APK를 다시 만들 때는 프로젝트 터미널에서 `./gradlew.bat assembleDebug`를 실행합니다. 결과는 `app/build/outputs/apk/debug/app-debug.apk`입니다. 다른 PC에서 만든 디버그 APK와 서명이 다르면 기존 앱을 제거하고 다시 설치해야 할 수 있습니다. 이때 앱에 저장된 최고 기록도 지워집니다.

## 한 판 규칙

- 12개 항목을 한 번씩 채웁니다. 한 라운드에 최대 세 번 굴리고, 한 번만 굴려도 기록할 수 있습니다. 고정한 주사위는 금색입니다. 다시 누르면 해당 주사위만 풀립니다. 세 번째 굴림 후에도 고정을 해제할 수 있지만 눈과 점수는 그대로이며 추가로 굴릴 수 없습니다.
- 왼쪽 1~6 칸은 해당 숫자만 합산합니다. 왼쪽 합이 63점 이상이면 보너스 35점을 받습니다.
- 트리플은 같은 눈 3개 이상, 포카드는 같은 눈 4개 이상, 풀하우스는 3개와 2개 조합일 때 전체 합입니다. 예를 들어 3, 5, 3, 6, 3에서 숫자 3은 9점이고 트리플은 20점입니다. 한 라운드에는 한 칸만 기록합니다. 같은 눈 5개는 풀하우스에 포함하지 않습니다.
- 스몰 스트레이트는 연속 4개 이상이면 15점, 라지 스트레이트는 연속 5개면 30점입니다. YATZY는 같은 눈 5개로 50점입니다. 조건에 맞지 않아도 0점으로 기록할 수 있습니다.
- 마지막 칸을 기록하면 합계를 비교해 기기 안에 최고 기록을 저장합니다. 진행 중인 판은 일시정지와 화면 재생성을 지원합니다. 앱 강제 종료 후 이어하기는 보장하지 않습니다.

## 코드 읽는 순서

Android Studio에서 Shift를 두 번 눌러 파일명을 검색합니다. 소스는 `app/src/main/java/kr/solo/yacht`에 있습니다.

| 순서 | 파일 | 살펴볼 내용 |
|---|---|---|
| 1 | Game.kt | Slot.points가 점수를 계산하고 Game이 주사위, 고정 위치, 점수표, 굴림 횟수를 보관합니다. |
| 2 | MainActivity.kt | YachtApp이 Game을 rememberSaveable로 보관하고 Board에 상태와 클릭 함수를 전달합니다. |
| 3 | Board.kt | Board가 점수판과 주사위를 그립니다. Pips는 Canvas에 눈을 그리며 Prompt는 확인 창을 표시합니다. |
| 4 | RollLoop.kt | rollLoop가 80ms씩 15회 기다리며 Game.advance를 호출합니다. finally에서 완료와 취소를 구분합니다. |

굴리기를 누르면 `startRoll`이 결과를 미리 뽑아 `target`에 둡니다. 화면은 `rolling && !paused`일 때만 LaunchedEffect를 구성합니다. 매 단계마다 frame이 변해도 키인 점수표 크기와 굴림 횟수는 그대로입니다. 일시정지하면 효과가 구성에서 빠지며, 재개하면 남은 단계만 새로 실행됩니다.

## 직접 확인하기

- **Logcat** 검색창에 `tag:YachtRoll`을 입력합니다. 굴리기 직후 1초 안에 일시정지를 누르고 2초 이상 기다린 뒤 계속하기를 누릅니다. START, TICK, PAUSE, CANCEL, RESUME, START, END의 실제 순서와 시각을 확인합니다. CANCEL이 나오기 전에 END가 먼저 찍히면 다음 굴리기에서 더 빨리 눌러 봅니다.
- 한 번 더 굴리면서 홈 화면으로 나갔다 돌아옵니다. 복귀 후 직접 계속하기를 누르기 전까지 TICK이 없는지 확인합니다. 같은 판에서 멈추기 전후의 frame과 rolls를 비교합니다.
- 자동 검사는 `./gradlew.bat testDebugUnitTest`로 실행합니다. 결과는 `app/build/reports/tests/testDebugUnitTest/index.html`에 있습니다. RollLoopTest에서 Standard output을 펼치면 가상 시각이 보입니다. 기기에서 찍은 Logcat과 구분합니다.
- 코드 변경 후 확인한 내용은 변경 단위마다 Git에 커밋합니다. `git log --oneline`으로 이력을 확인합니다. 저장소 공유가 필요하면 Android Studio에서 본인 계정으로 원격 저장소를 연결하고 채점자가 열 수 있게 설정합니다.
