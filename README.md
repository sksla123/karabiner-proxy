# Karabiner Proxy · 카라비네로 프록시

Minecraft의 상태를 Karabiner-Elements에 알려 주는 **macOS용 클라이언트 모드**입니다.

## 이 모드를 만든 계기

시작은 **M2 MacBook Air에서 Minecraft를 플레이할 때 느껴지는 클릭 지연**이었습니다. Prism Launcher의 Minecraft Java 26.3 환경에서 MX Anywhere 2S를 Bluetooth로 사용했는데, 마우스로 시점을 움직이는 것은 괜찮아 보여도 공격 반응이 늦어 PvE와 PvP를 즐기기 어려웠습니다. 싱글플레이와 멀티플레이 모두 같은 불편이 있었습니다.

테스트 과정에서 중요한 차이를 발견했습니다. **공격을 좌클릭 대신 마우스 4번 버튼에 지정하자 반응이 나아졌습니다.** 우클릭은 추가 확인에서 괜찮게 느껴졌기 때문에, 최초에 느낀 모든 불편을 하나의 원인으로 단정하지는 않았습니다. 이 프로젝트는 원인 분석을 끝낸 패치가 아니라, 실제로 효과가 있었던 버튼 우회 방법에서 출발했습니다.

엄지 버튼 대신 평소처럼 좌클릭으로 공격하기 위해 Karabiner-Elements에서 **물리 좌클릭을 4번 입력으로 변환**하고, 게임의 공격 키를 4번에 맞췄습니다. 이 구성으로 공격이 정상적으로 동작하는 것을 확인했고, 이후 우클릭도 5번으로 변환해 게임의 사용·설치 키와 맞췄습니다.

하지만 새로운 문제가 생겼습니다. Karabiner가 게임 창에서 항상 4·5번 입력을 보내면, 원래 좌·우클릭을 기대하는 **메뉴·인벤토리·상자 GUI를 마우스로 조작할 수 없었습니다.** 플레이 중에는 우회 입력을 유지하고, GUI에서는 지연 여부와 관계없이 일반 클릭을 쓸 수 있어야 했습니다. 게임 창만 활성화되어 있다는 조건으로는 타이틀 화면이나 월드 생성·로딩 화면도 구분할 수 없었습니다.

그래서 역할을 나눴습니다. **모드는 게임 내부 상태만 관찰하고, 클릭 변환은 외부 Karabiner가 담당**하도록 했습니다. 월드와 플레이어가 준비되고, 게임 창과 포인터가 활성 상태이며, GUI가 닫혀 있을 때만 변환을 허용하는 신호를 보냅니다. 메뉴를 열거나 게임 창을 벗어나면 일반 클릭으로 돌아갑니다. 이것이 Karabiner Proxy를 만든 이유입니다.

초기 버전에서는 실제 플레이와 GUI 사이의 자동 전환을 확인했습니다. 이후 게임 내에서 이 동작을 켜고 끌 수 있도록 **Enabled 설정과 선택값 저장 기능**을 추가했습니다.

> 이 모드는 클릭 지연의 원인을 고치는 패치가 아닙니다. 다른 버튼으로 바꾸었을 때 개선되는 환경을 위한 자동 전환 도구입니다. GUI의 원래 좌·우클릭 지연은 남을 수 있습니다.

## 작동 방식

```text
Minecraft 상태 관찰 → Karabiner 변수 전달 → Karabiner가 외부에서 버튼 변환
```

다음 조건이 모두 충족되면 변환을 허용합니다.

- 모드의 **Enabled** 설정이 ON
- 게임 창이 활성화되어 있고 최소화되지 않음
- 포인터가 게임 창 안에 있거나 플레이용 커서가 캡처됨
- 월드·플레이어·게임 모드가 존재하고 초기 로딩이 끝남
- GUI 화면과 로딩 오버레이가 없고 게임이 일시정지 상태가 아님

| 상황 | 예제 Karabiner 설정의 동작 |
|---|---|
| 월드 안에서 플레이 | 좌클릭 → 4번, 우클릭 → 5번 |
| 인벤토리·상자·제작대·채팅·일시정지 메뉴 | 원래 좌·우클릭 |
| 타이틀·서버 목록·월드 생성·로딩 | 원래 좌·우클릭 |
| 다른 앱 활성화 | 원래 좌·우클릭 |
| 커서가 캡처되지 않은 상태에서 게임 창 밖으로 이동 | 원래 좌·우클릭 |
| 게임 종료 또는 상태 신호 만료 | 원래 좌·우클릭 |

모드는 클릭을 가로채거나 취소하거나 다시 보내지 않습니다. 화면·창 상태를 읽는 Mixin만 사용합니다. 실제 변환은 Karabiner가 담당하며, 게임 안의 키 설정은 변환 결과에 맞춰야 합니다.

## 지원 환경

- macOS, Minecraft **Java Edition 26.3**
- Fabric Loader **0.19.5 이상**, Java **25 이상**
- Minecraft 26.3용 Fabric API
- Karabiner-Elements: `--set-variables-from-stdin`, `expression_if`, `system.now.milliseconds`를 지원하는 버전. 이 프로젝트의 실제 확인 버전은 17.0.0입니다. 구버전에서는 설치된 CLI의 지원 여부를 확인하세요.
- Karabiner 기본 설치 위치: `/Applications/Karabiner-Elements.app`

다른 Minecraft 버전은 지원 대상으로 선언하지 않습니다. 마우스 자체에는 종속되지 않지만, 포함한 예제는 **MX Anywhere 2S Bluetooth** 전용입니다.

## 설치

1. Minecraft를 종료합니다.
2. 사용하는 런처에서 Minecraft 26.3용 Fabric 프로필을 선택합니다. [Releases](../../releases)에서 `karabiner-proxy-*.jar`을 받아 같은 프로필의 게임 디렉터리 아래 `mods` 폴더에 넣습니다. Minecraft 26.3용 Fabric API도 같은 폴더에 넣습니다.
3. 같은 릴리스에서 `mx-anywhere-2s.rules.json`을 받아 `~/.config/karabiner/assets/complex_modifications/`에 복사합니다. 저장소에서는 `karabiner/` 폴더에 있습니다.
4. Karabiner 설정 → Devices에서 **MX Anywhere 2S**의 **Modify events**를 켭니다. 내장 트랙패드는 켤 필요가 없습니다.
5. Complex Modifications에서 **Karabiner Proxy: MX Anywhere 2S gameplay clicks** 규칙을 추가합니다. 기존의 무조건 좌·우클릭을 4·5번으로 바꾸는 규칙은 꺼야 합니다.
6. Minecraft에서 **공격/파괴 = 마우스 4번**, **사용/설치 = 마우스 5번**으로 지정합니다. GUI에서는 원래 좌·우클릭을 사용합니다.

### Enabled 설정

**설정 → 조작 → Karabiner Proxy Settings... → Enabled: ON / OFF**

- **ON:** 플레이 조건을 만족할 때만 외부 버튼 변환을 허용합니다. 기본값입니다.
- **OFF:** 비활성 신호를 보내고 일반 좌·우클릭을 사용합니다. Karabiner의 앱 인식 조건 자체를 삭제하거나 바꾸지는 않습니다.
- 선택은 인스턴스의 `config/karabiner_proxy.properties`에 저장되어 재실행 후에도 유지됩니다.

이 스위치는 Minecraft의 공격·사용 키 설정을 변경하지 않습니다. OFF 상태에서 일반 좌·우클릭으로 플레이하려면 인게임 키 설정도 직접 복원해야 합니다. 다시 ON으로 사용할 때는 Karabiner의 출력 버튼 번호에 맞추세요.

`karabiner/karabiner.example.json`은 독립적인 최소 전체 설정 예제입니다. **기존 설정 전체에 덮어쓰지 말고**, 위의 규칙 파일을 추가하는 방법을 권장합니다. 좌클릭 변경 항목이 GUI에서 숨겨져 있다면 Karabiner의 [Unsafe Configuration 설명](https://karabiner-elements.pqrs.org/docs/manual/operation/about-unsafe-configuration/)을 참고하세요.

예제의 앱 조건은 공식 Minecraft Launcher와 일부 서드파티 런처가 관리하는 Java 런타임 경로를 인식합니다. 맞춤 Java 경로를 사용하는 경우, 게임 창에 포커스를 둔 상태에서 Karabiner EventViewer의 **Frontmost Application** 기록을 확인하고 좌·우클릭 규칙의 `file_paths`를 실제 실행 경로에 맞게 수정하세요. 마우스가 다르면 EventViewer 또는 CLI에서 `vendor_id`, `product_id`를 확인해 변경하세요.

### 버튼을 다른 번호로 바꾸려면

Karabiner 예제의 `to.pointing_button`을 바꾼 뒤 Minecraft의 공격·사용 키도 같은 번호로 맞추면 됩니다. 모드는 버튼 번호를 알거나 변경하지 않습니다. 기기 일련번호, Bluetooth 주소, 사용자 이름, 개인 키보드 매핑은 예제에 포함하지 않았습니다.

### 스크롤

이 모드는 스크롤 방향이나 Scroll Reverser 설정을 변경하지 않습니다. 클릭 자동 전환과 스크롤 설정은 별개입니다.

## 신호와 장애 처리

백그라운드 작업자가 `karabiner_cli --set-variables-from-stdin` 프로세스 하나와 통신합니다. 게임 스레드에서는 프로세스를 실행하거나 응답을 기다리지 않습니다.

| 변수 | 의미 |
|---|---|
| `minecraft_remap_active` | 플레이 조건 충족: `1`, 그 외: `0` |
| `minecraft_remap_expires_at` | 신호의 유효기간, Unix 밀리초 |

상태 변경 시 작업자를 즉시 깨우고, 활성 상태에서는 250ms 간격으로 신호를 갱신합니다. 유효기간은 **마지막 게임 관찰 시점에서 1초**이므로 게임이 멈춰도 작업자가 오래된 활성 상태를 계속 갱신할 수 없습니다. 정상 종료 시 비활성 신호를 보내며, 강제 종료·CLI 장애 때는 마지막 신호가 만료됩니다. 창 전환은 Karabiner의 활성 앱 조건으로도 제한합니다.

비동기 통신이므로 GUI를 연 직후의 아주 빠른 클릭은 상태 전파와 경쟁할 수 있습니다. 이 모드가 실행되지 않거나 신호가 만료되면 기본 동작은 **변환 해제**입니다. 같은 변수를 공유하므로 여러 게임 인스턴스를 동시에 실행하는 구성은 지원하지 않습니다.

## 빌드와 테스트

JDK 25로 Gradle Wrapper를 실행합니다. Fabric Loom이 Minecraft 26.3과 Fabric 빌드 의존성을 내려받습니다. 배포 JAR에는 모드 코드와 리소스가 들어갑니다.

```sh
./gradlew build
```

결과는 `build/libs/karabiner-proxy-<버전>.jar`입니다. 테스트만 실행하려면 `./gradlew test`를 사용합니다.

테스트는 활성화 조건, Enabled 설정과 저장·복원, GUI/포커스/로딩 해제, 신호 만료, 게임 관찰 중단, 실제 하위 프로세스 stdin 전달, 종료 및 CLI 실행 실패를 확인합니다. 게임 로그에서 `[Karabiner Proxy]`를 검색하면 상태 전환을 확인할 수 있습니다. 자동 테스트가 실제 마우스의 체감 지연이나 모든 게임 화면을 보증하지는 않습니다.

## 릴리스 배포

GitHub Actions는 브랜치 푸시와 PR에서 빌드와 테스트를 실행합니다. `gradle.properties`의 `mod_version`과 일치하는 `v<버전>` 태그를 푸시하면 테스트 통과 후 [GitHub Releases](../../releases)에 모드 JAR과 Karabiner 규칙 JSON을 게시합니다. 예를 들어 `mod_version=0.2.1`이 들어 있는 커밋을 푸시한 뒤 다음 명령을 실행합니다.

```sh
git tag v0.2.1
git push origin v0.2.1
```

## 제거·복구

1. 게임을 종료하고 `karabiner-proxy-*.jar`을 제거합니다.
2. Karabiner에서 Proxy 규칙을 끕니다.
3. Minecraft의 공격/사용 키를 원하는 원래 값으로 복원합니다.

모드만 제거하면 신호가 만료되어 좌·우클릭 변환은 꺼집니다. 하지만 게임의 공격·사용 키가 4·5번에 남아 있으므로 키 설정도 함께 확인해야 합니다.

## 라이선스

MIT. Minecraft, Fabric, Karabiner-Elements와는 별개의 비공식 프로젝트입니다.

### 키 덮어쓰기와 Fn

Karabiner Proxy Settings의 **Override attack/use keys**는 기본적으로 켜져 있습니다. 공격과 사용 입력은 같은 화면에서 마우스 4~8번으로 선택하며, 물리 좌·우클릭이 각각 선택한 번호로 변환됩니다. 기존 Minecraft 키 설정은 덮어쓰기를 끄면 복원됩니다. Minecraft 키 설정 화면에서 해당 항목에는 `[Mod]`가 표시됩니다.

**Fn to left Control**을 켜면 Minecraft 창이 활성화된 동안 Fn 키를 왼쪽 Control로 변환합니다. 기본값은 꺼짐입니다. 모드는 선택된 Karabiner 프로필에 해당 규칙을 추가하며 Karabiner-Elements가 실행 중이어야 합니다. Karabiner Proxy의 상태 신호는 GUI에서 마우스 변환을 해제합니다.

### Karabiner rules and settings screen

On reaching the title screen, the mod checks the selected Karabiner profile. It asks before installing missing rules or updating older rules. The rule descriptions record the Minecraft and proxy versions. Declining leaves the Karabiner configuration unchanged. The settings screen is available from Mod Menu as well as Minecraft's Controls screen.
