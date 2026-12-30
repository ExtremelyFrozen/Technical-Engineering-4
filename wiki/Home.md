# Kenergy Engineering: Retechnicalized

这是 `Technical-Engineering-4-26.1.2` 的用户与开发者文档入口。

## 文档

- [玩家配置](Player-Config)：`te4-config.toml` / `te4-client.toml` 的全部配置项、禁用机器行为、数据包调参与排错。
- [KubeJS 轻度魔改](KubeJS-Modding)：`KERData` 只读查询、升级 `channel()` 写法、优先级与加载期校验说明。
- [附属模组开发](Addon-Development)：依赖方式、API 入口清单、自定义档位/升级/机器钩子的最小示例。

## 示例包

仓库的 [`examples/README.md`](https://github.com/ExtremelyFrozen/Technical-Engineering-4/blob/xingluo_dev_26.1.2/examples/README.md) 对应三套可直接使用的示例：

- `examples/player-config-datapack/`：机器数值与档位数据包覆写示例
- `examples/kubejs/`：KubeJS start/server 脚本示例
- `examples/addon/`：可编译的附属示例子工程（`./gradlew :examples:addon:compileJava`）

## 快速排错

1. 先确认主模组版本与 Minecraft / NeoForge 版本匹配（26.1.2 / NeoForge 26.1.2.122，当前模组版本 26.4.0.1）。
2. 机器异常时先看 `config/te4-config.toml`：`machine.disabledMachines` 是否列出了该机器 id 或方块 id，倍率配置是否越界。
3. 数据包改机器数值后执行 `/reload`；改线缆/频道/冷却剂档位定义后需退出世界重进或重启服务器。加载失败时查看日志里 `machine_stats` / 档位相关异常，修好非法字段后重新加载。