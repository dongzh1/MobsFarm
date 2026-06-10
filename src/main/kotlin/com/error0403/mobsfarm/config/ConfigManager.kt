package com.error0403.mobsfarm.config

import com.error0403.mobsfarm.hook.ItemManager
import com.error0403.mobsfarm.util.MobDataUtil
import com.xbaimiao.easylib.util.plugin
import org.bukkit.entity.EntityType
import org.bukkit.inventory.ItemStack

class ConfigManager {

    var worldMode = FilterMode.WHITELIST
        private set
    var worlds = mutableListOf<String>()
        private set
    var mobMode = FilterMode.WHITELIST
        private set
    var mobs = mutableListOf<EntityType>()
        private set
    var defaultMood = 0
        private set
    var maxMood = 100
        private set
    // key=生物类型, value=Map<物品配置字符串, 心情值>
    var feedItems = mutableMapOf<EntityType, MutableMap<String, Int>>()
        private set
    var breedItem = "GOLDEN_CARROT"
        private set
    var breedCooldown = 300
        private set
    var moodReset = 0
        private set

    private var maleSymbol = "§b♂"
    private var femaleSymbol = "§d♀"

    enum class FilterMode {
        WHITELIST, BLACKLIST
    }

    fun load() {
        val config = plugin.config

        worldMode = try {
            FilterMode.valueOf(config.getString("world-mode", "WHITELIST")!!.uppercase())
        } catch (_: IllegalArgumentException) { FilterMode.WHITELIST }

        worlds = config.getStringList("worlds").toMutableList()

        mobMode = try {
            FilterMode.valueOf(config.getString("mob-mode", "WHITELIST")!!.uppercase())
        } catch (_: IllegalArgumentException) { FilterMode.WHITELIST }

        mobs = config.getStringList("mobs").mapNotNull { name ->
            try { EntityType.valueOf(name.uppercase()) } catch (_: IllegalArgumentException) { null }
        }.toMutableList()

        maleSymbol = config.getString("gender.male", "§b♂")!!
        femaleSymbol = config.getString("gender.female", "§d♀")!!

        defaultMood = config.getInt("mood.default", 0)
        maxMood = config.getInt("mood.max", 100)

        feedItems.clear()
        val feedSection = config.getConfigurationSection("feed-items")
        feedSection?.getKeys(false)?.forEach { mobKey ->
            val entityType = try {
                EntityType.valueOf(mobKey.uppercase())
            } catch (_: IllegalArgumentException) { return@forEach }
            val itemSection = feedSection.getConfigurationSection(mobKey) ?: return@forEach
            val itemMap = mutableMapOf<String, Int>()
            itemSection.getKeys(false).forEach { itemKey ->
                itemMap[itemKey] = itemSection.getInt(itemKey)
            }
            feedItems[entityType] = itemMap
        }

        breedItem = config.getString("breed.item", "GOLDEN_CARROT")!!
        breedCooldown = config.getInt("breed.cooldown", 300)
        moodReset = config.getInt("breed.mood-reset", 0)
    }

    fun isWorldEnabled(worldName: String): Boolean {
        return when (worldMode) {
            FilterMode.WHITELIST -> worlds.contains(worldName)
            FilterMode.BLACKLIST -> !worlds.contains(worldName)
        }
    }

    fun isMobEnabled(entityType: EntityType): Boolean {
        return when (mobMode) {
            FilterMode.WHITELIST -> mobs.contains(entityType)
            FilterMode.BLACKLIST -> !mobs.contains(entityType)
        }
    }

    fun getGenderSymbol(gender: MobDataUtil.Gender): String {
        return when (gender) {
            MobDataUtil.Gender.MALE -> maleSymbol
            MobDataUtil.Gender.FEMALE -> femaleSymbol
        }
    }

    /**
     * 检查玩家手持物品是否匹配该生物的某个喂养配置, 返回心情值
     */
    fun getFeedValue(entityType: EntityType, itemStack: ItemStack): Int? {
        val items = feedItems[entityType] ?: return null
        for ((key, value) in items) {
            if (ItemManager.matchItem(itemStack, key)) return value
        }
        return null
    }

    /**
     * 检查玩家手持物品是否为交配物品
     */
    fun isBreedItem(itemStack: ItemStack): Boolean {
        return ItemManager.matchItem(itemStack, breedItem)
    }
}