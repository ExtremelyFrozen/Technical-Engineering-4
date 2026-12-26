# 未使用的资源

这里存放从 `src/main/resources/assets/kenergyengineering/` 移出的纹理。它们不被任何模型、blockstate
或代码引用，留在资源目录只会白白增大 jar，所以移到这里，**不参与打包**。

保留而不删除，是因为其中一部分是旧版界面纹理（旧的 modular / handler_parts / machine 图集），重制 GUI 时可能复用。
策略与 1.21.1 分支一致：已引用纹理留在资源目录，未引用纹理移出到 `unused-assets/`。

## 目录对应

移动时保持原相对路径，例如：

| 这里 | 原位置 |
|---|---|
| `textures/gui/modular/` | `assets/kenergyengineering/textures/gui/modular/` |
| `textures/gui/handler_parts/` | `assets/kenergyengineering/textures/gui/handler_parts/` |
| `textures/machine/` | `assets/kenergyengineering/textures/machine/` |
| `textures/block/ore/`、`textures/block/storage/` | `assets/kenergyengineering/textures/block/ore/`、`storage/` |
| 其余 `textures/gui/*.png`、`textures/item/*.png` 等 | 同名原路径 |

## 判定方法

1. 解析所有模型 JSON 的 `textures` / `parent` / `model` 字段
2. 扫描 Java 源码里的纹理路径字符串（含 `KERConstants` 的 `KER.id(...)`）
3. 两者都未命中的判为孤立

## 已知例外

流体流动纹理 `textures/block/fluid/liquid_*_flowing.png` 由流体注册动态拼接路径使用，静态扫描认不出来；
这 5 个文件仍在使用，**留在资源目录，不要移动**。

## 迁移记录

- 2026-12-26：将 26.1.2 旧 GUI 素材迁入 1.21.1 风格的控件角色目录（`panels` / `buttons` / `icons` / `slots` /
  `gauges` / `progress` / `legacy`）后，把旧 `gui/modular`、`gui/handler_parts`、`textures/machine`、
  重复的 `block/ore`、`block/storage` 纹理与未引用的零散物品纹理移到这里。
  当前已引用纹理（含手动修改的 `face_active_off.png`、`panel_config_legacy.png`）保持原内容，未覆盖或移动。