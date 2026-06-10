package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * MMOItems 物品适配器
 * 配置格式: mmoitems:TYPE:ID  例如 mmoitems:SWORD:my_sword
 */
object MMOItemsProvider : ItemProvider {

    override val name = "mmoitems"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("MMOItems") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        val parts = id.split(":", limit = 2)
        if (parts.size != 2) return null
        val typeName = parts[0]
        val itemId = parts[1]
        return try {
            val pluginClass = Class.forName("net.Indyuce.mmoitems.MMOItems")
            val pluginInst = pluginClass.getField("plugin").get(null)
            val typesManager = pluginInst.javaClass.getMethod("getTypes").invoke(pluginInst)
            val type = typesManager.javaClass.getMethod("get", String::class.java)
                .invoke(typesManager, typeName) ?: return null
            val item = pluginInst.javaClass.getMethod("getItem", type.javaClass, String::class.java)
                .invoke(pluginInst, type, itemId)
            item as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        val parts = id.split(":", limit = 2)
        if (parts.size != 2) return false
        val typeName = parts[0]
        val itemId = parts[1]
        return try {
            val nbtClass = Class.forName("io.lumine.mythic.lib.api.item.NBTItem")
            val nbtItem = nbtClass.getMethod("get", ItemStack::class.java).invoke(null, itemStack)
            val type = nbtItem.javaClass.getMethod("getString", String::class.java)
                .invoke(nbtItem, "MMOITEMS_ITEM_TYPE") as? String ?: return false
            val name = nbtItem.javaClass.getMethod("getString", String::class.java)
                .invoke(nbtItem, "MMOITEMS_ITEM_ID") as? String ?: return false
            type.equals(typeName, ignoreCase = true) && name.equals(itemId, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}