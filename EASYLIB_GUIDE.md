# EasyLib 使用指南

EasyLib 是一个强大的 Minecraft Paper 插件开发框架，提供了协程、定时任务、命令系统、监听器、配置文件和数据库等功能。

## 目录

- [项目配置](#项目配置)
- [插件主类](#插件主类)
- [协程系统](#协程系统)
- [定时任务 (Submit)](#定时任务-submit)
- [命令系统](#命令系统)
- [事件监听器](#事件监听器)
- [配置文件](#配置文件)
- [数据库使用](#数据库使用)
- [经济系统](#经济系统)
- [点券系统 (PlayerPoints)](#点券系统-playerpoints)
- [Redis 使用](#redis-使用)
- [GUI 界面系统](#gui-界面系统)

---

## 项目配置

### build.gradle.kts

```kotlin
plugins {
    kotlin("jvm") version "2.1.0"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.example"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    // Paper API
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")

    // Kotlin 标准库
    implementation(kotlin("stdlib"))

    // EasyLib 框架
    compileOnly("com.github.xbaimiao:EasyLib:3.0.8")

    // 数据库相关（如果需要）
    implementation("com.zaxxer:HikariCP:5.0.1")
    implementation("com.j256.ormlite:ormlite-core:6.1")
    implementation("com.j256.ormlite:ormlite-jdbc:6.1")
    implementation("mysql:mysql-connector-java:8.0.33")
}

tasks {
    shadowJar {
        archiveClassifier.set("")

        // 重定位依赖，避免冲突
        relocate("kotlin", "com.example.plugin.kotlin")
        relocate("com.zaxxer.hikari", "com.example.plugin.hikari")
        relocate("com.j256.ormlite", "com.example.plugin.ormlite")
    }

    build {
        dependsOn(shadowJar)
    }
}
```

---

## 插件主类

### 基础结构

```kotlin
package com.example.plugin

import com.xbaimiao.easylib.EasyPlugin
import org.bukkit.Bukkit

class MyPlugin : EasyPlugin() {

    companion object {
        // 静态变量，方便其他类访问
        lateinit var instance: MyPlugin
    }

    /**
     * 插件加载阶段
     * 在服务器启动时最早执行
     */
    override fun load() {
        instance = this
        logger.info("插件正在加载...")
    }

    /**
     * 插件启用阶段
     * 初始化所有功能
     */
    override fun enable() {
        logger.info("插件正在启用...")

        // 保存默认配置
        saveDefaultConfig()

        // 初始化其他功能...

        logger.info("插件启用完成！")
    }

    /**
     * 插件禁用阶段
     * 清理资源
     */
    override fun disable() {
        logger.info("插件正在禁用...")

        // 清理资源...

        logger.info("插件已禁用")
    }
}
```

---

## 协程系统

EasyLib 提供了基于 Kotlin 协程的异步编程支持。

### 引用的包

```kotlin
import com.xbaimiao.easylib.skedule.SynchronizationContext
import com.xbaimiao.easylib.skedule.launchCoroutine
```

### 基础用法

```kotlin
import com.xbaimiao.easylib.skedule.SynchronizationContext
import com.xbaimiao.easylib.skedule.launchCoroutine
import org.bukkit.entity.Player

/**
 * 异步处理玩家数据
 */
fun processPlayerData(player: Player) {
    // 启动协程，初始上下文为主线程
    launchCoroutine(SynchronizationContext.SYNC) {
        // 主线程操作
        val inventory = player.inventory.contents.clone()
        player.inventory.clear()

        // 切换到异步线程
        switchContext(SynchronizationContext.ASYNC)

        // 异步操作（耗时操作）
        val result = processData(inventory)
        saveToDatabase(result)

        // 切换回主线程
        switchContext(SynchronizationContext.SYNC)

        // 主线程操作
        player.sendMessage("处理完成！")
    }
}

// 模拟耗时操作
suspend fun processData(data: Array<ItemStack?>): String {
    // 处理数据...
    return "result"
}

suspend fun saveToDatabase(data: String) {
    // 保存到数据库...
}
```

### 实际案例：玩家出售物品

```kotlin
import com.xbaimiao.easylib.skedule.SynchronizationContext
import com.xbaimiao.easylib.skedule.launchCoroutine
import org.bukkit.entity.Player

fun Player.sellItems() {
    var totalMoney = 0

    launchCoroutine(SynchronizationContext.SYNC) {
        // 主线程：复制背包并清空
        val snapshot = this@sellItems.inventory.contents.clone()
        this@sellItems.inventory.clear()

        // 切换到异步线程
        switchContext(SynchronizationContext.ASYNC)

        // 异步：保存到数据库
        database.saveInventory(this@sellItems.uniqueId, snapshot)

        // 异步：计算价格
        for (item in snapshot) {
            if (item != null) {
                totalMoney += calculatePrice(item)
            }
        }

        // 切换回主线程
        switchContext(SynchronizationContext.SYNC)

        // 主线程：发放金币
        economy.give(this@sellItems, totalMoney.toDouble())
        this@sellItems.sendMessage("§a出售成功！获得 $totalMoney 金币")
    }
}
```

---

## 定时任务 (Submit)

EasyLib 提供了简单易用的定时任务系统。

### 引用的包

```kotlin
import com.xbaimiao.easylib.util.submit
import com.xbaimiao.easylib.task.EasyLibTask
```

### 基础用法

```kotlin
import com.xbaimiao.easylib.util.submit
import com.xbaimiao.easylib.task.EasyLibTask

// 延迟执行（1秒后执行，20 ticks = 1秒）
submit(delay = 20) {
    player.sendMessage("1秒后的消息")
}

// 周期执行（每5秒执行一次）
val task = submit(period = 100) {
    Bukkit.broadcastMessage("每5秒广播一次")
}

// 延迟 + 周期执行（10秒后开始，每5秒执行一次）
submit(delay = 200, period = 100) {
    // 定时任务逻辑
}

// 限制执行次数（最多执行10次）
submit(period = 20, maxRunningNum = 10) {
    // 最多执行10次
}

// 取消任务
task.cancel()
```

### 实际案例：撤离系统

```kotlin
import com.xbaimiao.easylib.util.submit
import com.xbaimiao.easylib.task.EasyLibTask

object EvacuationManager {
    private var particleTask: EasyLibTask? = null
    private var detectTask: EasyLibTask? = null

    fun start() {
        // 粒子显示任务（每2秒执行）
        particleTask = submit(period = 40) {
            showParticles()
        }

        // 撤离检测任务（每1秒执行）
        detectTask = submit(period = 20) {
            checkEvacuation()
        }
    }

    fun stop() {
        particleTask?.cancel()
        detectTask?.cancel()
    }

    private fun showParticles() {
        // 显示粒子逻辑
    }

    private fun checkEvacuation() {
        // 检测撤离逻辑
    }
}
```

---

## 命令系统

EasyLib 提供了强大的命令系统，支持参数、权限、Tab 补全等。

### 引用的包

```kotlin
import com.xbaimiao.easylib.command.command
import com.xbaimiao.easylib.command.ArgNode
import com.xbaimiao.easylib.util.CommandBody
import com.xbaimiao.easylib.util.ECommandHeader
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
```

### 基础结构

```kotlin
import com.xbaimiao.easylib.command.command
import com.xbaimiao.easylib.command.ArgNode
import com.xbaimiao.easylib.util.CommandBody
import com.xbaimiao.easylib.util.ECommandHeader
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

@ECommandHeader(command = "myplugin")
object CommandRegistry {

    /**
     * 无参数命令
     * 用法：/myplugin help
     */
    @CommandBody
    private val help = command<CommandSender>("help") {
        exec {
            sender.sendMessage("§6=== 插件帮助 ===")
            sender.sendMessage("§e/myplugin help - 显示帮助")
        }
    }

    /**
     * 玩家参数命令
     * 用法：/myplugin kick <玩家>
     */
    @CommandBody
    private val kick = command<CommandSender>("kick") {
        players { playerArg ->
            exec {
                val target = playerArg.value()
                if (target == null) {
                    sender.sendMessage("§c玩家不存在")
                    return@exec
                }
                target.kick()
                sender.sendMessage("§a已踢出玩家 ${target.name}")
            }
        }
    }

    /**
     * 多参数命令
     * 用法：/myplugin give <玩家> <物品> <数量>
     */
    @CommandBody
    private val give = command<CommandSender>("give") {
        players { playerArg ->
            arg("item") { itemArg ->
                arg(ArgNode("amount", exec = {
                    listOf("1", "64", "128")
                }, parse = {
                    it.toIntOrNull() ?: 1
                })) { amountArg ->
                    exec {
                        val target = playerArg.value()
                        val item = itemArg.value()
                        val amount = amountArg.value()

                        sender.sendMessage("§a给予 ${target?.name} ${amount}个 $item")
                    }
                }
            }
        }
    }
}
```

### 自定义参数节点

```kotlin
import com.xbaimiao.easylib.command.ArgNode
import com.xbaimiao.easylib.util.plugin

// 世界列表参数
private val worlds = ArgNode("worlds", exec = {
    plugin.config.getConfigurationSection("world")?.getKeys(false)?.toList() ?: emptyList()
}, parse = {
    it
})

// 使用自定义参数
@CommandBody
private val join = command<Player>("join") {
    arg(worlds) { worldArg ->
        exec {
            val worldName = worldArg.value()
            sender.sendMessage("§a正在加入世界: $worldName")
        }
    }
}
```

### 内置参数类型

```kotlin
// 玩家参数
players { playerArg ->
    exec {
        val player = playerArg.value()  // Player?
    }
}

// 布尔参数
booleans { boolArg ->
    exec {
        val value = boolArg.value()  // Boolean
    }
}

// 数字参数
number { numArg ->
    exec {
        val value = numArg.value()  // Double?
    }
}

// 世界参数
worlds { worldArg ->
    exec {
        val world = worldArg.value()  // World
    }
}

// 时间参数（支持 1s, 1m, 1h, 1d）
times { timeArg ->
    exec {
        val milliseconds = timeArg.value()  // Long
    }
}
```

---

## 事件监听器

EasyLib 简化了事件监听器的注册。

### 引用的包

```kotlin
import com.xbaimiao.easylib.util.EListener
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
```

### 基础用法

```kotlin
import com.xbaimiao.easylib.util.EListener
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

/**
 * 使用 @EListener 注解自动注册
 */
@EListener
object PlayerListener : Listener {

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = event.player
        player.sendMessage("§a欢迎来到服务器！")
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        val player = event.player
        // 清理玩家数据
    }
}
```

### 实际案例：全局事件监听

```kotlin
import com.xbaimiao.easylib.util.EListener
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.entity.PlayerDeathEvent

@EListener
object GlobalEventListener : Listener {

    /**
     * 玩家登录事件
     */
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = event.player

        // 检查异常状态
        if (player.isInvulnerable) {
            player.isInvulnerable = false
        }
    }

    /**
     * 玩家退出事件
     */
    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        val player = event.player

        // 清理数据
        cleanupPlayerData(player)
    }

    /**
     * 玩家死亡事件（高优先级）
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPlayerDeath(event: PlayerDeathEvent) {
        val player = event.entity

        // 取消死亡
        event.isCancelled = true

        // 自定义处理
        player.sendMessage("§c你死了！")
    }
}
```

---

## 配置文件

EasyLib 提供了简单的配置文件管理。

### 引用的包

```kotlin
import com.xbaimiao.easylib.chat.BuiltInConfiguration
import com.xbaimiao.easylib.chat.Lang
import com.xbaimiao.easylib.util.plugin
```

### 主配置文件 (config.yml)

```kotlin
import com.xbaimiao.easylib.util.plugin

// 读取配置
val worldPath = plugin.config.getString("worldPath") ?: "resource/"
val maxPlayers = plugin.config.getInt("maxPlayers", 100)
val enabled = plugin.config.getBoolean("enabled", true)

// 读取配置段
val worldSection = plugin.config.getConfigurationSection("world")
val worlds = worldSection?.getKeys(false)?.toList() ?: emptyList()

// 保存默认配置
plugin.saveDefaultConfig()

// 重载配置
plugin.reloadConfig()
```

### 自定义配置文件

```kotlin
import com.xbaimiao.easylib.chat.BuiltInConfiguration

// 创建自定义配置文件
val priceConfig = BuiltInConfiguration("price.yml")

// 读取配置
val diamondPrice = priceConfig.getInt("DIAMOND.price", 100)
val diamondNum = priceConfig.getInt("DIAMOND.num", 64)

// 获取所有键
val materials = priceConfig.getKeys(false)
```

### 语言文件 (lang.yml)

```kotlin
import com.xbaimiao.easylib.chat.Lang

// 读取语言文本
val message = Lang.asLangText<String>("join.success")

// 带参数的语言文本
val message = Lang.asLangText<String>("join.success", playerName, worldName)

// 发送给玩家
player.sendMessage(Lang.asLangText<String>("error.no-permission"))
```

### 配置文件示例

**config.yml**
```yaml
# 世界路径
worldPath: "resource/"

# 最大玩家数
maxPlayers: 100

# 世界配置
world:
  easy:
    goal: "1000,2000"
    board: 20000
    environment: "default"
  hard:
    goal: "5000,10000"
    environment: "nether"
```

**lang.yml**
```yaml
join:
  success: "§a成功加入世界 {0}"
  world-not-found: "§c世界 {0} 不存在"

error:
  no-permission: "§c你没有权限执行此操作"
```

---

## 数据库使用

EasyLib 支持 MySQL 和 SQLite 数据库。

### Gradle 依赖

```kotlin
dependencies {
    // HikariCP 连接池
    implementation("com.zaxxer:HikariCP:5.0.1")

    // ORMLite ORM 框架
    implementation("com.j256.ormlite:ormlite-core:6.1")
    implementation("com.j256.ormlite:ormlite-jdbc:6.1")

    // MySQL 驱动
    implementation("mysql:mysql-connector-java:8.0.33")
}

tasks {
    shadowJar {
        // 重定位依赖
        relocate("com.zaxxer.hikari", "com.example.plugin.hikari")
        relocate("com.j256.ormlite", "com.example.plugin.ormlite")
    }
}
```

### 引用的包

```kotlin
import com.j256.ormlite.field.DatabaseField
import com.j256.ormlite.table.DatabaseTable
import com.j256.ormlite.dao.Dao
import com.j256.ormlite.dao.DaoManager
import com.j256.ormlite.jdbc.JdbcConnectionSource
import com.j256.ormlite.table.TableUtils
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
```

### 数据库实体类

```kotlin
import com.j256.ormlite.field.DatabaseField
import com.j256.ormlite.table.DatabaseTable
import java.util.UUID

/**
 * 玩家数据实体
 */
@DatabaseTable(tableName = "player_data")
class PlayerData {

    @DatabaseField(id = true)
    var uuid: String = ""

    @DatabaseField
    var name: String = ""

    @DatabaseField
    var level: Int = 0

    @DatabaseField
    var money: Double = 0.0

    @DatabaseField
    var lastLogin: Long = 0

    // 无参构造函数（ORMLite 要求）
    constructor()

    constructor(uuid: UUID, name: String) {
        this.uuid = uuid.toString()
        this.name = name
    }
}
```

### MySQL 数据库实现

```kotlin
import com.j256.ormlite.dao.Dao
import com.j256.ormlite.dao.DaoManager
import com.j256.ormlite.jdbc.JdbcConnectionSource
import com.j256.ormlite.table.TableUtils
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.util.UUID

class MysqlDatabase {

    private lateinit var dataSource: HikariDataSource
    private lateinit var connectionSource: JdbcConnectionSource
    private lateinit var playerDao: Dao<PlayerData, String>

    /**
     * 初始化数据库连接
     */
    fun init(host: String, port: Int, database: String, user: String, password: String) {
        // 配置 HikariCP 连接池
        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:mysql://$host:$port/$database?useSSL=false&serverTimezone=UTC"
            username = user
            this.password = password
            driverClassName = "com.mysql.cj.jdbc.Driver"

            // 连接池配置
            maximumPoolSize = 10
            minimumIdle = 2
            connectionTimeout = 30000
            idleTimeout = 600000
            maxLifetime = 1800000
        }

        dataSource = HikariDataSource(config)

        // 创建 ORMLite 连接
        connectionSource = JdbcConnectionSource(
            "jdbc:mysql://$host:$port/$database?useSSL=false&serverTimezone=UTC",
            user,
            password
        )

        // 创建 DAO
        playerDao = DaoManager.createDao(connectionSource, PlayerData::class.java)

        // 创建表（如果不存在）
        TableUtils.createTableIfNotExists(connectionSource, PlayerData::class.java)
    }

    /**
     * 保存玩家数据
     */
    fun savePlayer(uuid: UUID, name: String, level: Int, money: Double) {
        val data = PlayerData(uuid, name).apply {
            this.level = level
            this.money = money
            this.lastLogin = System.currentTimeMillis()
        }
        playerDao.createOrUpdate(data)
    }

    /**
     * 获取玩家数据
     */
    fun getPlayer(uuid: UUID): PlayerData? {
        return playerDao.queryForId(uuid.toString())
    }

    /**
     * 删除玩家数据
     */
    fun deletePlayer(uuid: UUID) {
        playerDao.deleteById(uuid.toString())
    }

    /**
     * 获取所有玩家数据
     */
    fun getAllPlayers(): List<PlayerData> {
        return playerDao.queryForAll()
    }

    /**
     * 关闭数据库连接
     */
    fun close() {
        connectionSource.close()
        dataSource.close()
    }
}
```

### 使用示例

```kotlin
// 初始化数据库
val database = MysqlDatabase()
database.init(
    host = "localhost",
    port = 3306,
    database = "minecraft",
    user = "root",
    password = "password"
)

// 保存玩家数据
database.savePlayer(
    uuid = player.uniqueId,
    name = player.name,
    level = 10,
    money = 1000.0
)

// 获取玩家数据
val data = database.getPlayer(player.uniqueId)
if (data != null) {
    player.sendMessage("等级: ${data.level}, 金币: ${data.money}")
}

// 插件禁用时关闭连接
override fun disable() {
    database.close()
}
```

---

## 经济系统

EasyLib 提供了 Vault 经济系统的封装。

### 引用的包

```kotlin
import com.xbaimiao.easylib.bridge.economy.Vault
import org.bukkit.entity.Player
```

### 基础用法

```kotlin
import com.xbaimiao.easylib.bridge.economy.Vault
import org.bukkit.entity.Player

// 初始化 Vault
val vault = Vault()

// 给予金币
vault.give(player, 100.0)

// 扣除金币
vault.take(player, 50.0)

// 获取余额
val balance = vault.get(player)

// 检查是否有足够金币
if (vault.has(player, 100.0)) {
    vault.take(player, 100.0)
    player.sendMessage("§a购买成功！")
} else {
    player.sendMessage("§c金币不足！")
}
```

---

## 完整示例：简单的商店插件

```kotlin
package com.example.shop

import com.xbaimiao.easylib.EasyPlugin
import com.xbaimiao.easylib.bridge.economy.Vault
import com.xbaimiao.easylib.command.command
import com.xbaimiao.easylib.util.CommandBody
import com.xbaimiao.easylib.util.ECommandHeader
import com.xbaimiao.easylib.util.EListener
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.ItemStack

class ShopPlugin : EasyPlugin() {

    companion object {
        lateinit var vault: Vault
    }

    override fun enable() {
        saveDefaultConfig()
        vault = Vault()
        logger.info("商店插件已启用！")
    }
}

@ECommandHeader(command = "shop")
object ShopCommand {

    @CommandBody
    private val buy = command<Player>("buy") {
        arg("item") { itemArg ->
            exec {
                val itemName = itemArg.value()
                val price = plugin.config.getDouble("items.$itemName.price", 100.0)

                if (ShopPlugin.vault.has(sender, price)) {
                    ShopPlugin.vault.take(sender, price)

                    val material = Material.valueOf(itemName.uppercase())
                    sender.inventory.addItem(ItemStack(material, 1))

                    sender.sendMessage("§a购买成功！花费 $price 金币")
                } else {
                    sender.sendMessage("§c金币不足！需要 $price 金币")
                }
            }
        }
    }
}

@EListener
object ShopListener : Listener {

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        event.player.sendMessage("§a欢迎来到商店！使用 /shop buy <物品> 购买物品")
    }
}
```

---

## 点券系统 (PlayerPoints)

PlayerPoints 是一个流行的点券插件，EasyLib 提供了便捷的集成方式。

### Gradle 依赖

```kotlin
repositories {
    maven("https://repo.rosewooddev.io/repository/public/")
}

dependencies {
    // PlayerPoints API
    compileOnly("org.black_ixx:playerpoints:3.2.5")
}
```

### 引用的包

```kotlin
import org.black_ixx.playerpoints.PlayerPoints
import org.black_ixx.playerpoints.PlayerPointsAPI
import org.bukkit.entity.Player
import org.bukkit.Bukkit
```

### 初始化

```kotlin
import org.black_ixx.playerpoints.PlayerPoints
import org.black_ixx.playerpoints.PlayerPointsAPI

class MyPlugin : EasyPlugin() {

    companion object {
        lateinit var playerPointsAPI: PlayerPointsAPI
    }

    override fun enable() {
        // 获取 PlayerPoints API
        val playerPointsPlugin = Bukkit.getPluginManager().getPlugin("PlayerPoints") as? PlayerPoints
        if (playerPointsPlugin != null) {
            playerPointsAPI = playerPointsPlugin.api
            logger.info("PlayerPoints 已连接")
        } else {
            logger.warning("未找到 PlayerPoints 插件")
        }
    }
}
```

### 基础用法

```kotlin
import org.black_ixx.playerpoints.PlayerPointsAPI
import org.bukkit.entity.Player
import java.util.UUID

// 获取玩家点券
fun getPoints(player: Player): Int {
    return playerPointsAPI.look(player.uniqueId)
}

// 给予点券
fun givePoints(player: Player, amount: Int): Boolean {
    return playerPointsAPI.give(player.uniqueId, amount)
}

// 扣除点券
fun takePoints(player: Player, amount: Int): Boolean {
    return playerPointsAPI.take(player.uniqueId, amount)
}

// 设置点券
fun setPoints(player: Player, amount: Int): Boolean {
    return playerPointsAPI.set(player.uniqueId, amount)
}

// 检查是否有足够点券
fun hasPoints(player: Player, amount: Int): Boolean {
    return playerPointsAPI.look(player.uniqueId) >= amount
}
```

### 实际案例：点券商店

```kotlin
import org.black_ixx.playerpoints.PlayerPointsAPI
import com.xbaimiao.easylib.command.command
import com.xbaimiao.easylib.util.CommandBody
import com.xbaimiao.easylib.util.ECommandHeader
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

@ECommandHeader(command = "pointshop")
object PointShopCommand {

    @CommandBody
    private val buy = command<Player>("buy") {
        arg("item") { itemArg ->
            exec {
                val itemName = itemArg.value()
                val price = plugin.config.getInt("point-items.$itemName.price", 100)

                // 检查点券是否足够
                if (MyPlugin.playerPointsAPI.look(sender.uniqueId) >= price) {
                    // 扣除点券
                    if (MyPlugin.playerPointsAPI.take(sender.uniqueId, price)) {
                        // 给予物品
                        val material = Material.valueOf(itemName.uppercase())
                        sender.inventory.addItem(ItemStack(material, 1))
                        sender.sendMessage("§a购买成功！花费 $price 点券")
                    } else {
                        sender.sendMessage("§c扣除点券失败")
                    }
                } else {
                    val current = MyPlugin.playerPointsAPI.look(sender.uniqueId)
                    sender.sendMessage("§c点券不足！当前: $current, 需要: $price")
                }
            }
        }
    }

    @CommandBody
    private val balance = command<Player>("balance") {
        exec {
            val points = MyPlugin.playerPointsAPI.look(sender.uniqueId)
            sender.sendMessage("§a你当前拥有 §6$points §a点券")
        }
    }
}
```

### 离线玩家操作

```kotlin
import java.util.UUID

// 通过 UUID 操作离线玩家点券
fun getOfflinePoints(uuid: UUID): Int {
    return playerPointsAPI.look(uuid)
}

fun giveOfflinePoints(uuid: UUID, amount: Int): Boolean {
    return playerPointsAPI.give(uuid, amount)
}

fun takeOfflinePoints(uuid: UUID, amount: Int): Boolean {
    return playerPointsAPI.take(uuid, amount)
}
```

---

## Redis 使用

Redis 用于跨服务器通信、数据缓存和分布式锁。

### Gradle 依赖

```kotlin
dependencies {
    // Jedis - Redis Java 客户端
    implementation("redis.clients:jedis:5.0.0")
}

tasks {
    shadowJar {
        // 重定位 Jedis，避免冲突
        relocate("redis.clients.jedis", "com.example.plugin.jedis")
    }
}
```

### 引用的包

```kotlin
import redis.clients.jedis.JedisPool
import redis.clients.jedis.JedisPoolConfig
import redis.clients.jedis.JedisPubSub
import com.xbaimiao.easylib.util.RedisDistributedLock
```

### Redis 配置类

```kotlin
import com.zaxxer.hikari.HikariConfig
import org.bukkit.configuration.file.FileConfiguration

/**
 * Redis 配置类
 */
class RedisConfig(config: FileConfiguration) : JedisPoolConfig() {

    val host: String = config.getString("redis.host") ?: "localhost"
    val port: Int = config.getInt("redis.port", 6379)
    val password: String? = config.getString("redis.password")?.takeIf { it.isNotEmpty() }

    init {
        // 连接池配置
        maxTotal = 20              // 最大连接数
        maxIdle = 10               // 最大空闲连接数
        minIdle = 2                // 最小空闲连接数
        maxWaitMillis = 3000       // 最大等待时间
        testOnBorrow = true        // 获取连接时测试
        testOnReturn = false       // 归还连接时测试
        testWhileIdle = true       // 空闲时测试
    }
}
```

### 初始化 Redis 连接

```kotlin
import redis.clients.jedis.JedisPool
import com.xbaimiao.easylib.util.RedisDistributedLock

class MyPlugin : EasyPlugin() {

    companion object {
        lateinit var jedisPool: JedisPool
        lateinit var redisLock: RedisDistributedLock
        const val CHANNEL = "MyPlugin"  // Redis 频道名称
    }

    override fun enable() {
        // 初始化 Redis 配置
        val redisConfig = RedisConfig(config)

        logger.info("正在连接 Redis...")

        // 创建 Redis 连接池
        jedisPool = if (redisConfig.password != null) {
            // 带密码认证
            JedisPool(redisConfig, redisConfig.host, redisConfig.port, 1000, redisConfig.password)
        } else {
            // 无密码
            JedisPool(redisConfig, redisConfig.host, redisConfig.port)
        }

        // 测试连接
        try {
            jedisPool.resource.use { jedis ->
                jedis.ping()
            }
            logger.info("Redis 连接成功")
        } catch (e: Exception) {
            logger.severe("Redis 连接失败: ${e.message}")
            Bukkit.getPluginManager().disablePlugin(this)
            return
        }

        // 初始化分布式锁
        redisLock = RedisDistributedLock(jedisPool)

        // 启动 Redis 监听器
        startRedisListener()
    }

    override fun disable() {
        // 关闭 Redis 连接
        try {
            jedisPool.close()
        } catch (e: Exception) {
            logger.warning("关闭 Redis 连接时出错: ${e.message}")
        }
    }
}
```

### Redis 基础操作

```kotlin
import redis.clients.jedis.JedisPool

// 设置键值
fun setKey(key: String, value: String) {
    jedisPool.resource.use { jedis ->
        jedis.set(key, value)
    }
}

// 设置键值（带过期时间，单位：秒）
fun setKeyWithExpire(key: String, value: String, seconds: Int) {
    jedisPool.resource.use { jedis ->
        jedis.setex(key, seconds.toLong(), value)
    }
}

// 获取键值
fun getKey(key: String): String? {
    return jedisPool.resource.use { jedis ->
        jedis.get(key)
    }
}

// 删除键
fun deleteKey(key: String) {
    jedisPool.resource.use { jedis ->
        jedis.del(key)
    }
}

// 检查键是否存在
fun keyExists(key: String): Boolean {
    return jedisPool.resource.use { jedis ->
        jedis.exists(key)
    }
}

// 设置过期时间
fun setExpire(key: String, seconds: Int) {
    jedisPool.resource.use { jedis ->
        jedis.expire(key, seconds.toLong())
    }
}
```

### Redis 发布/订阅模式

#### 1. 创建消息监听器

```kotlin
import redis.clients.jedis.JedisPubSub

/**
 * Redis 消息监听器
 * 处理跨服务器消息
 */
class RedisListener : JedisPubSub() {

    /**
     * 接收到消息时调用
     * 注意：此方法在异步线程中执行
     */
    override fun onMessage(channel: String?, message: String?) {
        if (channel == MyPlugin.CHANNEL) {
            // 解析消息格式：类型|,|数据1|,|数据2|,|...
            val parts = message?.split("|,|") ?: return

            when (parts[0]) {
                "PLAYER_JOIN" -> {
                    handlePlayerJoin(parts)
                }
                "PLAYER_QUIT" -> {
                    handlePlayerQuit(parts)
                }
                "BROADCAST" -> {
                    handleBroadcast(parts)
                }
                "TELEPORT" -> {
                    handleTeleport(parts)
                }
            }
        }
    }

    /**
     * 处理玩家加入消息
     */
    private fun handlePlayerJoin(parts: List<String>) {
        if (parts.size < 3) return

        val playerName = parts[1]
        val serverName = parts[2]

        // 在主线程执行
        submit {
            Bukkit.broadcastMessage("§a玩家 $playerName 在服务器 $serverName 上线了")
        }
    }

    /**
     * 处理玩家退出消息
     */
    private fun handlePlayerQuit(parts: List<String>) {
        if (parts.size < 2) return

        val playerName = parts[1]

        submit {
            Bukkit.broadcastMessage("§c玩家 $playerName 下线了")
        }
    }

    /**
     * 处理广播消息
     */
    private fun handleBroadcast(parts: List<String>) {
        if (parts.size < 2) return

        val message = parts[1]

        submit {
            Bukkit.broadcastMessage(message)
        }
    }

    /**
     * 处理传送请求
     */
    private fun handleTeleport(parts: List<String>) {
        if (parts.size < 4) return

        val playerName = parts[1]
        val worldName = parts[2]
        val location = parts[3]

        submit {
            val player = Bukkit.getPlayerExact(playerName)
            if (player != null) {
                // 执行传送逻辑
                player.sendMessage("§a正在传送到 $worldName...")
            }
        }
    }
}
```

#### 2. 启动订阅

```kotlin
import com.xbaimiao.easylib.util.submit
import com.xbaimiao.easylib.task.EasyLibTask

class MyPlugin : EasyPlugin() {

    private var redisListener: RedisListener? = null
    private lateinit var subscribeTask: EasyLibTask

    private fun startRedisListener() {
        redisListener = RedisListener()

        // 在异步线程中订阅 Redis 频道
        subscribeTask = submit(async = true) {
            jedisPool.resource.use { jedis ->
                // 订阅频道（阻塞操作）
                jedis.subscribe(redisListener, CHANNEL)
            }
        }

        logger.info("Redis 监听器已启动")
    }

    override fun disable() {
        // 取消订阅
        try {
            redisListener?.unsubscribe()
            subscribeTask.cancel()
        } catch (e: Exception) {
            logger.warning("关闭 Redis 监听器时出错: ${e.message}")
        }

        jedisPool.close()
    }
}
```

#### 3. 发布消息

```kotlin
import redis.clients.jedis.JedisPool

/**
 * Redis 消息发布工具
 */
object RedisPush {

    /**
     * 发布玩家加入消息
     */
    fun pushPlayerJoin(playerName: String, serverName: String) {
        val message = "PLAYER_JOIN|,|$playerName|,|$serverName"
        publish(message)
    }

    /**
     * 发布玩家退出消息
     */
    fun pushPlayerQuit(playerName: String) {
        val message = "PLAYER_QUIT|,|$playerName"
        publish(message)
    }

    /**
     * 发布广播消息
     */
    fun pushBroadcast(text: String) {
        val message = "BROADCAST|,|$text"
        publish(message)
    }

    /**
     * 发布传送请求
     */
    fun pushTeleport(playerName: String, worldName: String, location: String) {
        val message = "TELEPORT|,|$playerName|,|$worldName|,|$location"
        publish(message)
    }

    /**
     * 发布消息到 Redis 频道
     */
    private fun publish(message: String) {
        MyPlugin.jedisPool.resource.use { jedis ->
            jedis.publish(MyPlugin.CHANNEL, message)
        }
    }
}
```

### Redis 分布式锁

```kotlin
import com.xbaimiao.easylib.util.RedisDistributedLock

/**
 * 使用分布式锁防止并发冲突
 */
fun processWithLock(key: String) {
    val lockKey = "lock:$key"

    // 尝试获取锁（超时时间 5 秒）
    if (MyPlugin.redisLock.tryLock(lockKey, 5000)) {
        try {
            // 执行需要同步的操作
            processData(key)
        } finally {
            // 释放锁
            MyPlugin.redisLock.unlock(lockKey)
        }
    } else {
        // 获取锁失败
        logger.warning("无法获取锁: $lockKey")
    }
}

fun processData(key: String) {
    // 处理数据...
}
```

### 实际案例：跨服聊天系统

```kotlin
import com.xbaimiao.easylib.util.EListener
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

@EListener
object CrossServerChatListener : Listener {

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = event.player

        // 发布玩家加入消息到所有服务器
        RedisPush.pushPlayerJoin(player.name, MyPlugin.serverName)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        val player = event.player

        // 发布玩家退出消息到所有服务器
        RedisPush.pushPlayerQuit(player.name)
    }

    @EventHandler
    fun onPlayerChat(event: AsyncPlayerChatEvent) {
        val player = event.player
        val message = event.message

        // 取消本地广播
        event.isCancelled = true

        // 格式化消息
        val formatted = "§7[§6${MyPlugin.serverName}§7] §f${player.name}§7: §f$message"

        // 发布到所有服务器
        RedisPush.pushBroadcast(formatted)

        // 在本服务器显示
        Bukkit.broadcastMessage(formatted)
    }
}
```

### Redis 配置文件示例

**config.yml**
```yaml
redis:
  host: "localhost"
  port: 6379
  password: ""  # 留空表示无密码

# 服务器名称（用于跨服识别）
serverName: "lobby"
```

---

## GUI 界面系统

EasyLib 提供了强大的 GUI 界面系统，可以轻松创建箱子界面。

### 引用的包

```kotlin
import com.xbaimiao.easylib.ui.PaperBasic
import com.xbaimiao.easylib.util.buildItem
import com.xbaimiao.easylib.util.ItemBuilder
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
```

### 基础 GUI 创建

```kotlin
import com.xbaimiao.easylib.ui.PaperBasic
import com.xbaimiao.easylib.util.buildItem
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Player

/**
 * 创建简单的 GUI
 */
fun openSimpleGui(player: Player) {
    // 创建 GUI（标题，玩家）
    val gui = PaperBasic(player, Component.text("§6我的GUI"))

    // 设置行数（1-6行，每行9个槽位）
    gui.rows(3)  // 3行 = 27个槽位

    // 设置物品到指定槽位
    val item = buildItem(Material.DIAMOND) {
        name = "§b钻石"
        lore.add("§7点击获取钻石")
    }
    gui.set(13, item)  // 设置到第13个槽位（中间位置）

    // 设置点击事件
    gui.onClick(13) {
        player.inventory.addItem(ItemStack(Material.DIAMOND, 1))
        player.sendMessage("§a获得了1个钻石！")
        player.closeInventory()
    }

    // 全局点击事件（取消所有点击）
    gui.onClick { event ->
        event.isCancelled = true
    }

    // 打开 GUI
    gui.open()
}
```

### 完整的 GUI 类

```kotlin
import com.xbaimiao.easylib.ui.PaperBasic
import com.xbaimiao.easylib.util.buildItem
import com.xbaimiao.easylib.util.ItemBuilder
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.Material
import org.bukkit.entity.Player

/**
 * 商店 GUI
 */
class ShopGui(private val player: Player) {

    private val legacySerializer = LegacyComponentSerializer.legacyAmpersand()

    /**
     * 构建并打开 GUI
     */
    fun build() {
        // 创建 GUI
        val title = legacySerializer.deserialize("§6§l商店")
        val gui = PaperBasic(player, title)

        // 设置为 6 行（54个槽位）
        gui.rows(6)

        // 填充背景
        fillBackground(gui)

        // 添加商品
        addItems(gui)

        // 添加关闭按钮
        addCloseButton(gui)

        // 全局点击事件
        gui.onClick { event ->
            event.isCancelled = true
        }

        // 打开 GUI
        gui.open()
    }

    /**
     * 填充背景
     */
    private fun fillBackground(gui: PaperBasic) {
        val background = buildItem(Material.GRAY_STAINED_GLASS_PANE) {
            name = " "
            flags.add(ItemBuilder.ItemBuilderFlag.HIDE_ATTRIBUTES)
        }

        // 填充所有槽位
        for (i in 0 until 54) {
            gui.set(i, background)
        }
    }

    /**
     * 添加商品
     */
    private fun addItems(gui: PaperBasic) {
        // 钻石
        val diamond = buildItem(Material.DIAMOND) {
            name = "§b钻石"
            lore.add("§7价格: §6100 金币")
            lore.add("§7")
            lore.add("§e点击购买")
        }
        gui.set(20, diamond)
        gui.onClick(20) {
            buyItem(player, Material.DIAMOND, 100)
        }

        // 铁锭
        val iron = buildItem(Material.IRON_INGOT) {
            name = "§f铁锭"
            lore.add("§7价格: §650 金币")
            lore.add("§7")
            lore.add("§e点击购买")
        }
        gui.set(22, iron)
        gui.onClick(22) {
            buyItem(player, Material.IRON_INGOT, 50)
        }

        // 金锭
        val gold = buildItem(Material.GOLD_INGOT) {
            name = "§6金锭"
            lore.add("§7价格: §675 金币")
            lore.add("§7")
            lore.add("§e点击购买")
        }
        gui.set(24, gold)
        gui.onClick(24) {
            buyItem(player, Material.GOLD_INGOT, 75)
        }
    }

    /**
     * 添加关闭按钮
     */
    private fun addCloseButton(gui: PaperBasic) {
        val closeButton = buildItem(Material.BARRIER) {
            name = "§c关闭"
            lore.add("§7点击关闭界面")
        }
        gui.set(49, closeButton)
        gui.onClick(49) {
            player.closeInventory()
        }
    }

    /**
     * 购买物品
     */
    private fun buyItem(player: Player, material: Material, price: Int) {
        if (MyPlugin.vault.has(player, price.toDouble())) {
            MyPlugin.vault.take(player, price.toDouble())
            player.inventory.addItem(ItemStack(material, 1))
            player.sendMessage("§a购买成功！")
        } else {
            player.sendMessage("§c金币不足！")
        }
    }
}

// 使用
fun openShop(player: Player) {
    ShopGui(player).build()
}
```

### 分页 GUI

```kotlin
import com.xbaimiao.easylib.ui.PaperBasic
import com.xbaimiao.easylib.util.buildItem
import org.bukkit.Material
import org.bukkit.entity.Player

/**
 * 分页 GUI
 */
class PagedGui(private val player: Player) {

    private var currentPage = 1
    private val itemsPerPage = 28  // 每页显示的物品数量
    private val allItems = mutableListOf<ItemStack>()  // 所有物品

    init {
        // 初始化物品列表
        for (i in 1..100) {
            allItems.add(buildItem(Material.DIAMOND) {
                name = "§b物品 #$i"
                lore.add("§7这是第 $i 个物品")
            })
        }
    }

    /**
     * 打开指定页
     */
    fun open(page: Int = 1) {
        currentPage = page

        val gui = PaperBasic(player, Component.text("§6物品列表 - 第${page}页"))
        gui.rows(6)

        // 填充背景
        fillBackground(gui)

        // 显示当前页的物品
        displayItems(gui)

        // 添加翻页按钮
        addPageButtons(gui)

        // 全局点击事件
        gui.onClick { event ->
            event.isCancelled = true
        }

        gui.open()
    }

    /**
     * 填充背景
     */
    private fun fillBackground(gui: PaperBasic) {
        val background = buildItem(Material.GRAY_STAINED_GLASS_PANE) {
            name = " "
        }
        for (i in 0 until 54) {
            gui.set(i, background)
        }
    }

    /**
     * 显示当前页的物品
     */
    private fun displayItems(gui: PaperBasic) {
        val startIndex = (currentPage - 1) * itemsPerPage
        val endIndex = minOf(startIndex + itemsPerPage, allItems.size)

        // 物品显示区域：第10-43槽位（跳过边框）
        val slots = listOf(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
        )

        var slotIndex = 0
        for (i in startIndex until endIndex) {
            if (slotIndex >= slots.size) break

            val item = allItems[i]
            val slot = slots[slotIndex]

            gui.set(slot, item)
            gui.onClick(slot) {
                player.inventory.addItem(item.clone())
                player.sendMessage("§a获得了 ${item.itemMeta.displayName()}")
            }

            slotIndex++
        }
    }

    /**
     * 添加翻页按钮
     */
    private fun addPageButtons(gui: PaperBasic) {
        val totalPages = (allItems.size + itemsPerPage - 1) / itemsPerPage

        // 上一页按钮
        if (currentPage > 1) {
            val prevButton = buildItem(Material.ARROW) {
                name = "§e上一页"
                lore.add("§7当前页: §6$currentPage")
                lore.add("§7点击返回上一页")
            }
            gui.set(48, prevButton)
            gui.onClick(48) {
                open(currentPage - 1)
            }
        } else {
            val prevButton = buildItem(Material.BARRIER) {
                name = "§7已经是第一页了"
            }
            gui.set(48, prevButton)
        }

        // 下一页按钮
        if (currentPage < totalPages) {
            val nextButton = buildItem(Material.ARROW) {
                name = "§e下一页"
                lore.add("§7当前页: §6$currentPage")
                lore.add("§7点击查看下一页")
            }
            gui.set(50, nextButton)
            gui.onClick(50) {
                open(currentPage + 1)
            }
        } else {
            val nextButton = buildItem(Material.BARRIER) {
                name = "§7已经是最后一页了"
            }
            gui.set(50, nextButton)
        }

        // 页码显示
        val pageInfo = buildItem(Material.PAPER) {
            name = "§6页码信息"
            lore.add("§7当前页: §e$currentPage")
            lore.add("§7总页数: §e$totalPages")
        }
        gui.set(49, pageInfo)
    }
}

// 使用
fun openPagedGui(player: Player) {
    PagedGui(player).open(1)
}
```

### 物品构建器 (ItemBuilder)

```kotlin
import com.xbaimiao.easylib.util.buildItem
import com.xbaimiao.easylib.util.ItemBuilder
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag

// 基础物品
val item1 = buildItem(Material.DIAMOND_SWORD) {
    name = "§b神剑"
    lore.add("§7攻击力: §c+10")
    lore.add("§7")
    lore.add("§e右键使用")
}

// 带附魔的物品
val item2 = buildItem(Material.DIAMOND_SWORD) {
    name = "§6传说之剑"
    lore.add("§7攻击力: §c+50")

    // 添加附魔
    enchant(Enchantment.SHARPNESS, 5)
    enchant(Enchantment.FIRE_ASPECT, 2)

    // 隐藏附魔信息
    flags.add(ItemBuilder.ItemBuilderFlag.HIDE_ENCHANTS)
}

// 自定义模型数据
val item3 = buildItem(Material.STICK) {
    name = "§c魔杖"
    customModelData = 1001
}

// 设置数量
val item4 = buildItem(Material.DIAMOND) {
    name = "§b钻石"
    amount = 64
}

// 发光效果（无附魔）
val item5 = buildItem(Material.STICK) {
    name = "§e发光的棍子"
    shiny = true  // 添加发光效果
}

// 玩家头颅
val item6 = buildItem(Material.PLAYER_HEAD) {
    name = "§aSteve的头"
    skullOwner = "Steve"
}
```

### 实际案例：确认 GUI

```kotlin
import com.xbaimiao.easylib.ui.PaperBasic
import com.xbaimiao.easylib.util.buildItem
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Player

/**
 * 确认 GUI
 * 用于需要玩家确认的操作
 */
class ConfirmGui(
    private val player: Player,
    private val title: String,
    private val onConfirm: () -> Unit,
    private val onCancel: () -> Unit = {}
) {

    fun open() {
        val gui = PaperBasic(player, Component.text(title))
        gui.rows(3)

        // 填充背景
        val background = buildItem(Material.GRAY_STAINED_GLASS_PANE) {
            name = " "
        }
        for (i in 0 until 27) {
            gui.set(i, background)
        }

        // 确认按钮（绿色）
        val confirmButton = buildItem(Material.GREEN_WOOL) {
            name = "§a§l确认"
            lore.add("§7点击确认操作")
        }
        gui.set(11, confirmButton)
        gui.onClick(11) {
            player.closeInventory()
            onConfirm()
        }

        // 取消按钮（红色）
        val cancelButton = buildItem(Material.RED_WOOL) {
            name = "§c§l取消"
            lore.add("§7点击取消操作")
        }
        gui.set(15, cancelButton)
        gui.onClick(15) {
            player.closeInventory()
            onCancel()
        }

        // 全局点击事件
        gui.onClick { event ->
            event.isCancelled = true
        }

        gui.open()
    }
}

// 使用示例
fun deleteWorld(player: Player, worldName: String) {
    ConfirmGui(
        player = player,
        title = "§c确认删除世界？",
        onConfirm = {
            // 执行删除操作
            player.sendMessage("§a世界 $worldName 已删除")
        },
        onCancel = {
            player.sendMessage("§7已取消删除")
        }
    ).open()
}
```

### GUI 槽位计算

```kotlin
/**
 * GUI 槽位布局（6行54个槽位）
 *
 * 0  1  2  3  4  5  6  7  8
 * 9  10 11 12 13 14 15 16 17
 * 18 19 20 21 22 23 24 25 26
 * 27 28 29 30 31 32 33 34 35
 * 36 37 38 39 40 41 42 43 44
 * 45 46 47 48 49 50 51 52 53
 */

// 计算行列对应的槽位
fun getSlot(row: Int, col: Int): Int {
    return row * 9 + col
}

// 示例：第2行第4列
val slot = getSlot(1, 3)  // 结果：12

// 中心位置（3行GUI）
val centerSlot3Rows = 13

// 中心位置（6行GUI）
val centerSlot6Rows = 22
```

---

## 总结

EasyLib 提供了完整的插件开发工具链：

1. **协程系统** - 简化异步编程
2. **定时任务** - 轻松创建周期任务
3. **命令系统** - 强大的命令框架
4. **事件监听** - 简化事件注册
5. **配置文件** - 便捷的配置管理
6. **数据库** - 完整的数据持久化方案
7. **经济系统** - Vault 集成
8. **点券系统** - PlayerPoints 集成
9. **Redis** - 跨服通信和分布式锁
10. **GUI 界面** - 强大的箱子界面系统
11. **物品工具** - 便捷的物品判断和操作

---

## 物品工具方法

EasyLib 提供了一系列便捷的物品判断和操作方法。

### 物品判断

#### 判断是否为空气

```kotlin
import com.xbaimiao.easylib.util.isAir
import com.xbaimiao.easylib.util.isNotAir

val item: ItemStack? = player.inventory.itemInMainHand

// 判断是否为空气
if (item.isAir()) {
    player.sendMessage("手上没有物品")
}

// 判断是否不是空气
if (item.isNotAir()) {
    player.sendMessage("手上有物品")
}
```

#### 获取物品显示名称

```kotlin
import com.xbaimiao.easylib.util.displayName

val item: ItemStack = player.inventory.itemInMainHand
val name = item.displayName  // 如果有displayName返回displayName,否则返回type.name
```

#### 判断物品名称

```kotlin
import com.xbaimiao.easylib.util.hasName

val item: ItemStack = player.inventory.itemInMainHand

// 判断物品名称是否包含指定文本(支持颜色代码)
if (item.hasName("钻石剑")) {
    player.sendMessage("这是钻石剑")
}
```

#### 判断物品Lore

```kotlin
import com.xbaimiao.easylib.util.hasLore

val item: ItemStack = player.inventory.itemInMainHand

// 判断是否有lore
if (item.hasLore()) {
    player.sendMessage("物品有描述")
}

// 判断lore是否包含指定文本
if (item.hasLore("传说")) {
    player.sendMessage("这是传说物品")
}
```

### 背包操作

#### 给予物品

```kotlin
import com.xbaimiao.easylib.util.giveItem

val item = ItemStack(Material.DIAMOND, 10)

// 给予物品,背包满时掉落到地上
player.giveItem(item)

// 给予物品,背包满时不掉落
player.giveItem(item, drop = false)
```

#### 检查背包是否有物品

```kotlin
import com.xbaimiao.easylib.util.hasItem

val inventory = player.inventory

// 方式1: 使用ItemStack检查
val targetItem = ItemStack(Material.DIAMOND)
if (inventory.hasItem(targetItem, amount = 10)) {
    player.sendMessage("你有10个钻石")
}

// 方式2: 使用lambda表达式检查
if (inventory.hasItem(amount = 5) { this.hasName("chunk_stone1") }) {
    player.sendMessage("你有5个chunk_stone1")
}

// 方式3: 检查是否有至少1个符合条件的物品
if (inventory.hasItem { this.type == Material.DIAMOND_SWORD && this.hasLore("锋利") }) {
    player.sendMessage("你有锋利的钻石剑")
}
```

#### 消耗背包物品

```kotlin
import com.xbaimiao.easylib.util.takeItem

val inventory = player.inventory

// 方式1: 使用ItemStack消耗
val targetItem = ItemStack(Material.DIAMOND)
if (inventory.takeItem(amount = 10) { this.isSimilar(targetItem) }) {
    player.sendMessage("成功消耗10个钻石")
} else {
    player.sendMessage("钻石不足")
}

// 方式2: 使用lambda表达式消耗
if (inventory.takeItem(amount = 1) { this.hasName("chunk_stone5") }) {
    player.sendMessage("成功消耗1个chunk_stone5")
} else {
    player.sendMessage("没有chunk_stone5")
}

// 重要: 先检查再消耗
if (inventory.hasItem(amount = 5) { this.hasName("特殊材料") }) {
    if (inventory.takeItem(amount = 5) { this.hasName("特殊材料") }) {
        player.sendMessage("成功消耗5个特殊材料")
    }
}
```

### 物品Meta修改

```kotlin
import com.xbaimiao.easylib.util.modifyMeta
import org.bukkit.inventory.meta.ItemMeta

val item = ItemStack(Material.DIAMOND_SWORD)

// 修改物品Meta
item.modifyMeta<ItemMeta> {
    setDisplayName("§c传说之剑")
    lore = listOf("§7这是一把传说之剑", "§7攻击力: §c+100")
}
```

### 完整示例: 物品消耗系统

```kotlin
import com.xbaimiao.easylib.util.*

fun expandChunk(player: Player, chunkLevel: Int) {
    val inventory = player.inventory
    val chunkStoneName = "chunk_stone$chunkLevel"
    val price = 10000

    // 1. 检查金币
    if (vault[player] < price) {
        player.sendMessage("§c源质不足! 需要: §d$price")
        return
    }

    // 2. 检查chunk_stone
    if (!inventory.hasItem(amount = 1) { this.hasName(chunkStoneName) }) {
        player.sendMessage("§c缺少物品: $chunkStoneName")
        return
    }

    // 3. 扣除金币
    vault.take(player, price.toDouble())

    // 4. 消耗chunk_stone
    if (!inventory.takeItem(amount = 1) { this.hasName(chunkStoneName) }) {
        // 消耗失败,退还金币
        vault.give(player, price.toDouble())
        player.sendMessage("§c物品消耗失败")
        return
    }

    // 5. 执行扩展
    player.sendMessage("§a成功扩展区块!")
}
```

### 注意事项

1. **先检查再消耗**: 使用 `hasItem()` 检查后再使用 `takeItem()` 消耗
2. **失败回滚**: 如果消耗失败,记得退还已扣除的资源
3. **空值安全**: 使用 `isAir()` 和 `isNotAir()` 判断物品是否存在
4. **颜色代码**: `hasName()` 方法会自动处理颜色代码
5. **Lambda匹配**: `hasItem()` 和 `takeItem()` 支持灵活的lambda表达式匹配条件


使用 EasyLib 可以大大提高 Minecraft 插件的开发效率！
