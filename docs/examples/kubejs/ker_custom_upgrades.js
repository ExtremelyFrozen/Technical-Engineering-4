// KubeJS 自定义升级示例：使用 kenergyengineering:upgrade 构建器创建
// 「全局倍率 ×9 + 批处理 +9」自定义升级。
//
// 运行目录：run/client/kubejs/startup_scripts/ 或 run/server/kubejs/startup_scripts/
// 也可放入任意整合包的 kubejs/startup_scripts/。
StartupEvents.registry('item', event => {
  event.create('global_batch_9', 'kenergyengineering:upgrade')
    .displayName('Global x9 + Batch +9')
    .texture('kenergyengineering:item/upgrade/augmented_levelup')
    .category('tier')
    .family('kubejs')
    .tier(9)
    .global(9)
    .batch(9)
    .maxPerMachine(1)
})