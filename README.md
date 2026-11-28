## Virgo

A Graphical user interface of [Clash.Meta](https://github.com/MetaCubeX/Clash.Meta) for Android

### Feature

Feature of [Clash.Meta](https://github.com/MetaCubeX/Clash.Meta)

### Requirement

- Android 5.0+ (minimum)
- Android 7.0+ (recommend)
- `armeabi-v7a` , `arm64-v8a`, `x86` or `x86_64` Architecture

### Build

1. Update submodules

   ```bash
   git submodule update --init --recursive
   ```

2. Install **OpenJDK 11**, **Android SDK**, **CMake** and **Golang**

3. Create `local.properties` in project root with

   ```properties
   sdk.dir=/path/to/android-sdk
   ```

4. (Optional) Custom app package name. Add the following configuration to `local.properties`.

   ```properties
   # config your ownn applicationId, or it will be 'com.liomix.virgo'
   custom.application.id=com.my.compile.clash
   # remove application id suffix, or the applicaion id will be 'com.liomix.virgo.alpha'
   remove.suffix=true

5. Create `signing.properties` in project root with

   ```properties
   keystore.path=/path/to/keystore/file
   keystore.password=<key store password>
   key.alias=<key alias>
   key.password=<key password>
   ```

6. Build

   ```bash
   ./gradlew app:assembleAlphaRelease
   ```

### Automation

APP package name is `com.liomix.virgo.meta`

- Toggle Clash.Meta service status
  - Send intent to activity `com.liomix.virgo.ExternalControlActivity` with action `com.liomix.virgo.meta.action.TOGGLE_CLASH`
- Start Clash.Meta service
  - Send intent to activity `com.liomix.virgo.ExternalControlActivity` with action `com.liomix.virgo.meta.action.START_CLASH`
- Stop Clash.Meta service
  - Send intent to activity `com.liomix.virgo.ExternalControlActivity` with action `com.liomix.virgo.meta.action.STOP_CLASH`
- Import a profile
  - URL Scheme `clash://install-config?url=<encoded URI>` or `clashmeta://install-config?url=<encoded URI>`

### Release

- 版本号在项目根 `build.gradle.kts` 的 `versionName` / `versionCode` 手动修改。
- 出包：`./gradlew :app:assembleMetaRelease`；未提供 `signing.properties` 时回退使用 debug 签名。

