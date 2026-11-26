# MC-Computertest

Minecraft 26.3 / Fabric 客户端模组：30 秒或 60 秒的 FPS、网络、硬件性能采样，生成一张「夜之城」风格的诊断卡，附带危险度评分和本地结果存档。

## 功能

- 30/60 秒测试：自动打开 F3+3 采集网络数据，1 Hz 采样，结束后自动关闭
- 采样内容：FPS 最大/最小/平均、帧率曲线、上传/下载速率、延迟、CPU/GPU/内存/Java/区块
- 结果界面：重新测试、保存 PNG、13 项可选打码（玩家名、头像、服务器名、硬件型号等）
- 评分与评语：按采样数据给出危险度评级和本地评语
- 结果存档：多次测试保存在本地，可随时回看最近一次

## 使用

装进 `mods/` 后进入游戏：

```text
/ptest            打开测试菜单
/ptest start [秒]  开始测试（默认 60 秒）
/ptest menu       打开菜单（同 /ptest）
```

保存的卡片在 Minecraft 实例的 `screenshots/` 下。模组只做客户端采样，不修改服务端，也不需要服务端安装。

## 构建

需要 JDK 25（26.x 线）。

```bash
# Windows
gradlew.bat build
# Linux / macOS
./gradlew build
```

产物在 `build/libs/computertest-0.4.0.jar`。本仓库 `dist/` 下也附带了一份最新的成品 jar，方便直接下载。

若 Gradle 找不到 JDK 25，可在用户级 `~/.gradle/gradle.properties` 里指定：

```properties
org.gradle.java.installations.paths=C:/path/to/jdk-25
```

## 目录

```text
src/main/java/com/wong/computertest/   模组源码
src/main/resources/                    fabric.mod.json 与图标
dist/                                  成品 jar
```

## 许可

MIT
