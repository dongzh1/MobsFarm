# MobsFarm

Minecraft 生物农场插件，为指定生物添加性别与心情系统，通过喂养提升心情，心情满后可交配生崽。

## 环境要求

- Spigot / Paper 1.14.4+
- EasyLib 框架

## 功能

- 世界白名单/黑名单过滤
- 生物类型白名单/黑名单过滤
- 生物自动分配性别 (♂/♀)，头顶显示性别与心情值
- 性别、心情值通过 PDC 持久化存储
- 按生物类型配置不同的喂养物品及心情增长值
- 心情满后使用指定物品触发公母交配，生成幼崽
- 交配冷却机制
- 所有文本可通过 `lang.yml` 自定义

## 物品插件兼容

通过统一物品适配器，喂养和交配物品支持以下来源：

| 来源 | 配置格式 | 示例 |
|---|---|---|
| 原版 | `材料名` | `WHEAT` |
| MythicMobs | `mythicmobs:ID` | `mythicmobs:magic_wheat` |
| MMOItems | `mmoitems:类型:ID` | `mmoitems:SWORD:my_sword` |
| NeigeItems | `neigeitems:ID` | `neigeitems:golden_feed` |
| ItemsAdder | `itemsadder:命名空间:ID` | `itemsadder:ns:item` |
| Oraxen | `oraxen:ID` | `oraxen:custom_carrot` |
| CraftEngine | `craftengine:命名空间:ID` | `craftengine:ns:item` |

插件启动时自动检测已安装的物品插件，未安装的会被跳过。

## 配置文件

### config.yml

```yaml
# 世界过滤
world-mode: WHITELIST
worlds:
  - world

# 生物过滤
mob-mode: WHITELIST
mobs:
  - COW
  - PIG
  - SHEEP
  - CHICKEN
  - RABBIT

# 性别符号
gender:
  male: "§b♂"
  female: "§d♀"

# 心情值
mood:
  default: 0
  max: 100

# 喂养 (按生物类型区分，支持多物品插件)
feed-items:
  COW:
    WHEAT: 10
    mythicmobs:magic_wheat: 30
  PIG:
    CARROT: 10
    neigeitems:golden_feed: 40

# 交配
breed:
  item: GOLDEN_CARROT
  cooldown: 300
  mood-reset: 0
```

### lang.yml

所有玩家可见的文本均可自定义，支持 `{0}`, `{1}` 占位符。

## 玩法

1. 在配置的世界中，指定生物生成时自动获得随机性别和初始心情值
2. 手持对应物品右键生物进行喂养，提升心情值
3. 空手右键查看生物性别和心情信息
4. 心情值满后，手持交配物品右键生物，自动搜索 5 格内异性同类配对生崽
5. 交配后双方心情重置，进入冷却期

## 构建

```bash
./gradlew shadowJar
```

产物位于 `build/libs/MobsFarm-1.0.0.jar`。
