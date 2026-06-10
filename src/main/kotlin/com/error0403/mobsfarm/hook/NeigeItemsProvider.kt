package com.error0403.mobsfarm.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object NeigeItemsProvider : ItemProvider {

    override val name = "neigeitems"

    override fun isAvailable(): Boolean {
        return Bukkit.getPluginManager().getPlugin("NeigeItems") != null
    }

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        return try {
            val managerClass = Class.forName("pers.neige.neigeitems.manager.ItemManager")
            val instance = managerClass.getField("INSTANCE").get(null)
            val result = instance.javaClass.getMethod(
                "getItemStack",
                String::class.java,
                Player::class.java,
                String::class.java
            ).invoke(instance, id, player, null)
            result as? ItemStack
        } catch (_: Exception) { null }
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        return try {
            val utilClass = Class.forName("pers.neige.neigeitems.utils.ItemUtils")
            val itemId = utilClass.getMethod("getItemId", ItemStack::class.java)
                .invoke(null, itemStack) as? String
            itemId.equals(id, ignoreCase = true)
        } catch (_: Exception) { false }
    }
}
