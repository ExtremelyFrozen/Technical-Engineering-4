// KubeJS 服务端脚本示例：只读查询 KER 数据驱动内容。
// 放置位置：整合包或运行目录的 kubejs/server_scripts/；/reload 或重启后生效。
let kerExampleLogged = false

ServerEvents.tick(event => {
  if (kerExampleLogged) return
  kerExampleLogged = true
  console.info('KER_EXAMPLE machine_stats=' + String(KERData.machineStats('kenergyengineering:machine_pulverizer')))
  console.info('KER_EXAMPLE channels=' + String(KERData.upgradeChannels()))
  console.info('KER_EXAMPLE transmission_tiers=' + String(KERData.transmissionTiers()))
  console.info('KER_EXAMPLE channel_tiers=' + String(KERData.channelTiers()))
  console.info('KER_EXAMPLE coolant_tiers=' + String(KERData.coolantTiers()))
})