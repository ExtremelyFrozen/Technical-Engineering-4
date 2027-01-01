// KubeJS 服务端脚本示例：只读查询 KER 数据驱动内容。
// 放置位置：整合包或运行目录的 kubejs/server_scripts/；/reload 或重启后生效。
let kerExampleLogged = false

// 自定义虚空采掘配方：upgrade 可用物品 id、#标签 字符串或原版 Ingredient 对象；
// outputs / fluids 的 chance 总和不能超过 1。
ServerEvents.recipes(event => {
  event.custom({
    type: 'kenergyengineering:virtual_mining',
    upgrade: 'kenergyengineering:ice_levelup',
    outputs: [
      { item: 'minecraft:ice', count: 2, chance: 0.5 },
      { item: '#c:gems/diamond', count: 1, chance: 0.0625 }
    ],
    fluids: [
      { fluid: 'minecraft:water', amount: 250, chance: 0.25 }
    ],
    priority: 10
  }).id('ker_example:virtual_ice')
})

ServerEvents.tick(event => {
  if (kerExampleLogged) return
  kerExampleLogged = true
  console.info('KER_EXAMPLE machine_stats=' + String(KERData.machineStats('kenergyengineering:machine_pulverizer')))
  console.info('KER_EXAMPLE channels=' + String(KERData.upgradeChannels()))
  console.info('KER_EXAMPLE transmission_tiers=' + String(KERData.transmissionTiers()))
  console.info('KER_EXAMPLE channel_tiers=' + String(KERData.channelTiers()))
  console.info('KER_EXAMPLE coolant_tiers=' + String(KERData.coolantTiers()))
})