# Karabiner Proxy · 카라비네로 프록시

Minecraft의 상태를 Karabiner-Elements에 알려 주는 **macOS용 클라이언트 모드**입니다.

마우스 4·5번에 공격·사용을 지정하면 클릭 지연을 우회할 수 있지만, Karabiner에서 좌·우클릭을 항상 4·5번으로 바꾸면 메뉴와 인벤토리를 조작할 수 없습니다. Karabiner Proxy는 **실제 플레이 중에만 외부 버튼 변환이 켜지도록** 상태를 전달합니다.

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
2. [Releases](../../releases)에서 JAR을 받아 해당 Fabric 인스턴스의 `mods` 폴더에 넣습니다. Fabric API도 필요합니다.
3. `karabiner/mx-anywhere-2s.rules.json`을 `~/.config/karabiner/assets/complex_modifications/`에 복사합니다.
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

예제의 앱 조건은 Prism이 관리하는 Java 실행 경로에만 맞습니다. 다른 런처라면 EventViewer → Frontmost Application에서 실제 실행 경로를 확인해 `file_paths`를 조정하세요. 마우스가 다르면 EventViewer/CLI에서 `vendor_id`, `product_id`를 확인해 변경하세요.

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

이 저장소는 이미 설치된 Minecraft 26.3의 공개된 클래스와 Fabric 라이브러리로 컴파일하는 간단한 로컬 빌드를 사용합니다. Minecraft나 외부 라이브러리를 JAR에 포함하지 않습니다.

Prism으로 26.3 + Fabric + Fabric API를 한 번 실행한 뒤:

```sh
python3 test.py
python3 build.py
```

기본 Prism 경로는 `~/Library/Application Support/PrismLauncher`입니다. 필요한 경우 `PRISM_ROOT`, `MINECRAFT_INSTANCE` 환경 변수로 바꿀 수 있습니다. 결과는 `dist/karabiner-proxy-0.2.0+mc26.3.jar`입니다.

테스트는 활성화 조건, Enabled 설정과 저장·복원, GUI/포커스/로딩 해제, 신호 만료, 게임 관찰 중단, 실제 하위 프로세스 stdin 전달, 종료 및 CLI 실행 실패를 확인합니다. 게임 로그에서 `[Karabiner Proxy]`를 검색하면 상태 전환을 확인할 수 있습니다. 자동 테스트가 실제 마우스의 체감 지연이나 모든 게임 화면을 보증하지는 않습니다.

## 제거·복구

1. 게임을 종료하고 `karabiner-proxy-*.jar`을 제거합니다.
2. Karabiner에서 Proxy 규칙을 끕니다.
3. Minecraft의 공격/사용 키를 원하는 원래 값으로 복원합니다.

모드만 제거하면 신호가 만료되어 좌·우클릭 변환은 꺼집니다. 하지만 게임의 공격·사용 키가 4·5번에 남아 있으므로 키 설정도 함께 확인해야 합니다.

## 라이선스

MIT. Minecraft, Fabric, Karabiner-Elements와는 별개의 비공식 프로젝트입니다.
