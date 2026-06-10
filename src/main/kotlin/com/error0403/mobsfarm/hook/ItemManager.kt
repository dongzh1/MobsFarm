package com.error0403.mobsfarm.hook

import com.error0403.mobsfarm.MobsFarm
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object ItemManager {

    private val providers = mutableMapOf<String, ItemProvider>()

    fun init() {
        providers.clear()
        register(VanillaProvider)
        register(MythicMobsProvider)
        register(MMOItemsProvider)
        register(NeigeItemsProvider)
        register(ItemsAdderProvider)
        register(OraxenProvider)
        register(CraftEngineProvider)

        val available = providers.values.filter { it.isAvailable() }.map { it.name }
        MobsFarm.instance.logger.info("已加载物品适配器: ${available.joinToString(", ")}")
    }

    private fun register(provider: ItemProvider) {
        providers[provider.name.lowercase()] = provider
    }

    /**
     * 解析配置字符串, 格式: "provider:id" 或 "MATERIAL"(原版简写)
     * 例: "mythicmobs:magic_wheat", "mmoitems:SWORD:my_sword", "WHEAT"
     */
    private fun parse(key: String): Pair<ItemProvider, String>? {
        val colonIndex = key.indexOf(':')
        if (colonIndex == -1) {
            // 没有冒号, 当作原版物品
            return VanillaProvider to key
        }
        val prefix = key.substring(0, colonIndex).lowercase()
        val id = key.substring(colonIndex + 1)
        val provider = providers[prefix]
        if (provider != null && provider.isAvailable()) {
            return provider to id
        }
        // 前缀不匹配任何 provider, 尝试当作原版物品
        return VanillaProvider to key
    }

    fun getItemStack(key: String, player: Player? = null): ItemStack? {
        val (provider, id) = parse(key) ?: return null
        return provider.getItemStack(id, player)
    }

    fun matchItem(itemStack: ItemStack, key: String): Boolean {
        val (provider, id) = parse(key) ?: return false
        return provider.matchItem(itemStack, id)
    }
}