package com.error0403.mobsfarm.hook

import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object VanillaProvider : ItemProvider {

    override val name = "vanilla"

    override fun isAvailable() = true

    override fun getItemStack(id: String, player: Player?): ItemStack? {
        val material = try {
            Material.valueOf(id.uppercase())
        } catch (_: IllegalArgumentException) { return null }
        return ItemStack(material)
    }

    override fun matchItem(itemStack: ItemStack, id: String): Boolean {
        val material = try {
            Material.valueOf(id.uppercase())
        } catch (_: IllegalArgumentException) { return false }
        return itemStack.type == material
    }
}
