# Validation

Initial build: 2026-11-29.

Environment: Apple silicon macOS, Minecraft Java Edition 26.3, Fabric Loader 0.19.5, Fabric API 0.162.0+26.3, Java 25, Karabiner-Elements 17.0.0.

- Automated tests: 29 passing checks, including state gates, persistent Enabled switch, malformed/failed settings handling, stale observations, actual subprocess stdin, GUI transitions, close and missing CLI.
- Compilation: succeeded against the exact installed, unobfuscated Minecraft client and its libraries.
- Karabiner rule import format and lease expression: accepted by the installed Karabiner CLI linter.
- Independent code review: no important or critical findings.
- Runtime startup: both 0.1.0 and 0.2.0 are listed by Fabric, the bridge starts successfully, and Minecraft reaches its initial GUI with remapping inactive.
- Initial gameplay and inventory/container interaction: user confirmed working with 0.1.0. Logs also show activation inside a ready world and deactivation when a GUI opens.
- 0.2.0 settings screen runtime verification pending. Focus switching, rapid transitions and perceived latency beyond that user report remain manual checks. Automated transport tests do not establish physical input behavior.

Before calling an environment verified, check:

1. At the title screen and world creation/loading screens, mouse buttons retain their original GUI actions.
2. Inside a ready world without a GUI, buttons map to the configured attack/use bindings.
3. Inventory, container, chat and pause screens restore ordinary clicks, including Shift-click and dragging.
4. Switching applications or releasing/moving the cursor outside the game disables remapping.
5. Game shutdown or a stale game thread expires remapping without leaving a stuck state.

State propagation is asynchronous; rapid screen changes and clicks can race. Multiple simultaneous game clients are not supported.
