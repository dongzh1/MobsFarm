package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object MythicMobsProvider : ItemProvider {

    override val name = "mythicmobs"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("MythicMobs") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        return try {
            val clazz = Class.forName("io.lumine.mythic.bukkit.MythicBukkit")
            val inst = clazz.getMethod("inst").invoke(null)
            val itemManager = inst.javaClass.getMethod("getItemManager").invoke(inst)
            val result = itemManager.javaClass.getMethod("getItemStack", String::class.java)
                .invoke(itemManager, id)
            result as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        return try {
            val clazz = Class.forName("io.lumine.mythic.bukkit.MythicBukkit")
            val inst = clazz.getMethod("inst").invoke(null)
            val itemManager = inst.javaClass.getMethod("getItemManager").invoke(inst)
            val nbtItem = itemManager.javaClass.getMethod("getMythicTypeFromItem", ItemStack::class.java)
                .invoke(itemManager, itemStack) as? String
            nbtItem.equals(id, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}
