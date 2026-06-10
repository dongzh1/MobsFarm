package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object OraxenProvider : ItemProvider {

    override val name = "oraxen"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("Oraxen") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        return try {
            val clazz = Class.forName("io.th0rgal.oraxen.api.OraxenItems")
            val builder = clazz.getMethod("getItemById", String::class.java)
                .invoke(null, id) ?: return null
            builder.javaClass.getMethod("build").invoke(builder) as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        return try {
            val clazz = Class.forName("io.th0rgal.oraxen.api.OraxenItems")
            val itemId = clazz.getMethod("getIdByItem", ItemStack::class.java)
                .invoke(null, itemStack) as? String
            itemId.equals(id, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}
