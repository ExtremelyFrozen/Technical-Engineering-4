# 附属模组开发

KER 提供不依赖 KubeJS 的纯 Java API，位于 `com.modularmc.kenergy.api` 包。附属模组只需要编译期依赖主模组，不需要在运行时依赖 KubeJS。

## 依赖方式

当前主仓库的 `examples/addon/` 是一个可编译的最小示例工程，已纳入 `settings.gradle`：

```bash
./gradlew :examples:addon:compileJava
```

它通过 `compileOnly` 引用主工程输出与编译类路径，不会打包进主模组 jar：

```groovy
dependencies {
    compileOnly files(rootProject.sourceSets.main.output)
    compileOnly files(rootProject.sourceSets.main.compileClasspath)
}
```

外部独立附属工程可将构建好的主模组 jar 放入 `libs/` 后以 `compileOnly files('libs/kenergyengineering-1.21.1-21.4.1.5.jar')` 引入（当前项目未发布公共 Maven 坐标，以实际构建产物文件名为准），并保留自己的 NeoForge / Mixin 开发依赖。

## API 入口清单

| 目录/类型 | 入口 | 用途 |
|---|---|---|
| 升级通道 | `UpgradeChannels`、`KERUpgrades.registerChannel` | 注册命名通道与合并规则（`ADD` / `MULTIPLY` / `MAX` 或自定义 reducer）；第三方通道必须带自己的命名空间，重复注册抛错。 |
| 升级构建 | `UpgradeBuilder`、`KERUpgrades.builder()`、`KERUpgrades.register(DeferredRegister.Items, ...)` | 用代码构建或注册升级卡；支持 `.channel(id, value)` 与旧六通道方法。 |
| 升级效果 | `UpgradeEffect`、`UpgradeDefinition`、`UpgradeDefinitions` | 命名通道表效果；旧构造器/getter 仍可用但已弃用并转发到内置通道；数据包定义优先。 |
| 机器注册 | `KERMachines.register(MachineDefinition)` | 注册附属机器身份；统一接入配置禁用、创造栏、配方过滤与 XEI 判定。 |
| 机器基类 | `CmMachineBlockEntity` | 继承后实现 `inventorySize()`、`machineType()`，自动获得升级槽、升级结算与自定义状态持久化。 |
| 机器钩子 | `MachineUpgradeHooks` | `onUpgradesChanged`、`onMachineTick`、`onRecipeCompleted` 三钩子与 `customState`；内置机器与继承基类的附属机器直接覆写即可。 |
| 自定义状态 | `MachineStateStore` | 受限标量状态存储（`int` / `double` / `boolean` / `String`），键必须是带命名空间的 `ResourceLocation`；随机器存档写入 `custom_state`。 |
| 线缆档位 | `TransmissionTiers` | 注册/绑定线缆传输档位；内置 `glass` / `quartz` / `azure` / `star` 与附属走同一入口。 |
| 频道档位 | `ChannelTiers`、`ChannelTierDefinition` | 注册/绑定频道共享存储档位（物品槽上限、流体容量、能量容量）。 |
| 冷却剂档位 | `CoolantTiers`、`Coolant`、`Coolants` | 注册冷却剂档位定义；物品通过 `coolant_tier` DataMap 绑定，准入标签仍为 `c:coolants`。 |
| 数据映射 | `KERDataMaps`、`MachineStats` | 机器基础数值、档位绑定等 DataMap 常量与查询辅助。 |

## 最小示例：升级通道与升级卡

```java
public final class MyAddon {
    public static final String MOD_ID = "mymod";
    public static final ResourceLocation POWER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "power");
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    static {
        KERUpgrades.registerChannel(POWER.toString(), 1.0, UpgradeChannels.MergeRule.ADD);
    }

    public static final DeferredHolder<Item, CustomUpgradeItem> CARD =
        KERUpgrades.register(ITEMS, "power_card", b -> b
            .category("modifier")
            .tier(1)
            .maxPerMachine(2)
            .channel(POWER.toString(), 1.05));
}
```

同一条通道叠加两张 `1.05` 卡，按 `ADD` 规则结算为 `1.10`。

## 最小示例：机器钩子与自定义状态

```java
public class MyMachineBlockEntity extends CmMachineBlockEntity {
    private static final ResourceLocation TICKS = ResourceLocation.fromNamespaceAndPath("mymod", "ticks");

    public MyMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public int inventorySize() { return 1; }
    @Override public int machineType() { return 1000; }

    @Override
    public void onMachineTick(CmMachineBlockEntity machine) {
        MachineStateStore state = customState(machine);
        state.putInt(TICKS, state.getInt(TICKS, 0) + 1);
    }
}
```

注意：

- `onMachineTick` 每服务端 tick 调用一次，机器被禁用时不调用；
- `onUpgradesChanged` 只在生效升级集合（物品 id/顺序、tier、specialization）变化时触发，`channels` 已按各通道规则结算，只包含偏离 identity 的通道；
- `onRecipeCompleted` 只在配方成功提交产出后触发，失败/回滚不触发；
- 状态键必须带命名空间，值只接受有限 `double`、非空 `String`、`int`、`boolean`；不要尝试塞入任意 NBT。

## 最小示例：自定义档位

```java
ResourceLocation cableTier = ResourceLocation.fromNamespaceAndPath("mymod", "cable");
TransmissionTiers.register(cableTier, 5_000L, 500L);
TransmissionTiers.bind(MY_CABLE_BLOCK.get(), cableTier);

ResourceLocation channelTier = ResourceLocation.fromNamespaceAndPath("mymod", "channel");
ChannelTiers.register(channelTier, new ChannelTierDefinition(32, 1000, 5000));
ChannelTiers.bind(MY_CHANNEL_BLOCK.get(), channelTier);

ResourceLocation coolantTier = ResourceLocation.fromNamespaceAndPath("mymod", "coolant");
CoolantTiers.register(coolantTier, new Coolant(7, 30, 32));
```

冷却剂物品通过数据包 `data/kenergyengineering/data_maps/item/coolant_tier.json` 绑定到档位 id，并把物品加入 `c:coolants` 标签：

```json
{
  "replace": false,
  "values": {
    "mymod:example_coolant": "mymod:example_coolant"
  }
}
```

## 禁用附属机器

不需要新增配置体系：把附属机器注册进 `KERMachines` 后，玩家在 `config/te4-config.toml` 的 `machine.disabledMachines` 里填入机器类型 id 或方块 id 即可全局禁用：

```toml
[machine]
    disabledMachines = ["mymod:my_machine"]
```

与内置机器一致，禁用后停止 tick、阻断交互、不暴露 capability，并隐藏创造栏/配方/XEI 入口；扳手旋转与拆卸仍可用。

## 完整示例工程

对照 `examples/addon/src/main/java/com/example/keraddon/`：

- `ExampleAddon`：注册通道、升级卡、机器方块/方块实体、自定义三档位与绑定、`KERMachines` 定义；
- `ExampleMachineBlockEntity`：继承 `CmMachineBlockEntity` 并覆写三钩子；
- `src/main/resources/data/...`：冷却剂 `coolant_tier` DataMap 与 `c:coolants` 标签示例。