# 私有修复版构建

本分支基于上游 2.36，包含微鲸系统一键清理结束后的 Home 恢复，见 [W50A 记录](devices/whaley-w50a.md)。

使用 Java 17 和现有 Android SDK 构建，保持仓库原有依赖版本：

```sh
./gradlew :app:testStandardReleaseUnitTest
./gradlew :app:assembleStandardRelease -PaerialApplicationId=app.orchard.tv.lexus
```

`aerialApplicationId` 同时用于应用包名和复活同步账户类型，避免与原版账户冲突。代码的 namespace 和组件类名仍为 `app.orchard.tv`；例如主界面组件是 `app.orchard.tv.lexus/app.orchard.tv.MainActivity`。

签名配置沿用项目的 `local/signing.properties` 和其中指向的 keystore。后续覆盖更新必须使用首次安装私有版的同一签名；妥善离线备份该目录，不能提交密钥或密码。未配置时会回退到本机 debug 签名，不应作为这台电视的后续更新包。

原版与私有版可同时安装。隐藏原版会保留其数据，回滚时可以重新显示原版并恢复原版守护授权，不需要卸载或清除数据。原版应用内升级使用上游签名，不能用于更新私有包；后续更新应继续构建此分支。
