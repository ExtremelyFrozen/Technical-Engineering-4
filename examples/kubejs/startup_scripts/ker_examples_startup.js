// KubeJS 启动脚本示例：注册一张使用命名通道的升级卡。
// 放置位置：整合包或运行目录的 kubejs/startup_scripts/；需要重启游戏生效。
StartupEvents.registry('item', event => {
  event.create('ker_example_power_card', 'kenergyengineering:upgrade')
    .displayName('KER Example Power Card')
    .texture('kenergyengineering:item/upgrade/efficiency_levelup')
    .category('modifier')
    .family('kubejs')
    .tier(1)
    .maxPerMachine(2)
    // 省略命名空间时自动补 kenergyengineering；等价于 'kenergyengineering:power'。
    .channel('power', 0.92)
})