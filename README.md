![](https://s1.ax1x.com/2020/08/14/dPNYx1.png)

## 双包安装

使用 JDK 17 运行 `bash gradlew build`。从 `plugin/build/libs/` 选择一种包，停服替换旧插件，同一服务端只能安装一种。

- `-shared.jar` 需要 [TabooLibProvider 6.5.1](https://github.com/wcpe/taboolib/releases/tag/v6.5.1)，与其他插件共享框架和 Kotlin 运行库。
- `-embedded.jar` 内嵌所选框架模块，可在没有共享提供者时使用。业务依赖仍须按原要求安装。

合并到默认分支后，Latest 自动构建并更新预发布。Snapshot 由维护者手动输入 `X.Y.Z-SNAPSHOT`。Release 只在默认分支历史上的 `vX.Y.Z` 标签触发正式发布。每条发布通道都执行完整构建。

> 虚拟实体解决方案。

# Adyeshach
下面的命令可在本地构建插件。

**Windows 平台**
```shell
gradlew.bat clean build
```

**macOS/Linux 平台**
```shell
./gradlew clean build
```
