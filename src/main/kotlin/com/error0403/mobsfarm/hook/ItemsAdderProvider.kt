package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object ItemsAdderProvider : ItemProvider {

    override val name = "itemsadder"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("ItemsAdder") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        return try {
            val clazz = Class.forName("dev.lone.itemsadder.api.CustomStack")
            val instance = clazz.getMethod("getInstance", String::class.java)
                .invoke(null, id) ?: return null
            instance.javaClass.getMethod("getItemStack").invoke(instance) as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        return try {
            val clazz = Class.forName("dev.lone.itemsadder.api.CustomStack")
            val instance = clazz.getMethod("byItemStack", ItemStack::class.java)
                .invoke(null, itemStack) ?: return false
            val namespacedId = instance.javaClass.getMethod("getNamespacedID")
                .invoke(instance) as? String
            namespacedId.equals(id, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}
