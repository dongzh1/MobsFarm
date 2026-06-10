package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object CraftEngineProvider : ItemProvider {

    override val name = "craftengine"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("CraftEngine") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        return try {
            val clazz = Class.forName("net.momirealms.craftengine.bukkit.api.CraftEngineItems")
            val result = clazz.getMethod("buildItem", String::class.java)
                .invoke(null, id)
            result as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        return try {
            val clazz = Class.forName("net.momirealms.craftengine.bukkit.api.CraftEngineItems")
            val itemId = clazz.getMethod("getCustomItemId", ItemStack::class.java)
                .invoke(null, itemStack) as? String
            itemId.equals(id, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}
