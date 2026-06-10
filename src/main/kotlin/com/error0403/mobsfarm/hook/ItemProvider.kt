package com.error0403.mobsfarm.hook

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

interface ItemProvider {

    val name: String

    fun isAvailable(): Boolean

    fun getItemStack(id: String, player: Player? = null): ItemStack?

    fun matchItem(itemStack: ItemStack, id: String): Boolean
}
