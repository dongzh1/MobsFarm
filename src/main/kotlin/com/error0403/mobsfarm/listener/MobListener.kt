package com.error0403.mobsfarm.listener

import com.error0403.mobsfarm.MobsFarm
import com.error0403.mobsfarm.config.LangManager
import com.error0403.mobsfarm.util.MobDataUtil
import com.xbaimiao.easylib.util.EListener
import org.bukkit.entity.Ageable
import org.bukkit.entity.LivingEntity
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.CreatureSpawnEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.inventory.EquipmentSlot

@EListener
object MobListener : Listener {

    @EventHandler
    fun onCreatureSpawn(event: CreatureSpawnEvent) {
        val entity = event.entity
        val config = MobsFarm.configManager

        if (!config.isWorldEnabled(entity.world.name)) return
        if (!config.isMobEnabled(entity.type)) return

        MobDataUtil.initMob(entity)
    }

    @EventHandler
    fun onPlayerInteractEntity(event: PlayerInteractEntityEvent) {
        if (event.hand != EquipmentSlot.HAND) return
        val entity = event.rightClicked as? LivingEntity ?: return
        if (!MobDataUtil.isFarmMob(entity)) return

        val player = event.player
        val item = player.inventory.itemInMainHand
        val config = MobsFarm.configManager

        // 尝试交配
        if (config.isBreedItem(item) && MobDataUtil.isMoodFull(entity)) {
            handleBreed(event, entity)
            return
        }

        // 尝试喂养
        val feedValue = config.getFeedValue(entity.type, item)
        if (feedValue != null) {
            if (MobDataUtil.isMoodFull(entity)) {
                player.sendMessage(LangManager.get("feed.mood-full"))
                return
            }
            item.amount -= 1
            MobDataUtil.addMood(entity, feedValue)
            val mood = MobDataUtil.getMood(entity)
            player.sendMessage(LangManager.get("feed.success", mood, config.maxMood))
            event.isCancelled = true
            return
        }

        // 空手查看信息
        val gender = MobDataUtil.getGender(entity) ?: return
        val genderSymbol = config.getGenderSymbol(gender)
        val mood = MobDataUtil.getMood(entity)
        player.sendMessage(LangManager.get("info.header"))
        player.sendMessage(LangManager.get("info.gender", genderSymbol))
        player.sendMessage(LangManager.get("info.mood", mood, config.maxMood))
        if (MobDataUtil.isOnCooldown(entity)) {
            player.sendMessage(LangManager.get("info.breed-cooldown"))
        }
    }

    private fun handleBreed(event: PlayerInteractEntityEvent, entity: LivingEntity) {
        val player = event.player
        val config = MobsFarm.configManager
        val gender = MobDataUtil.getGender(entity) ?: return

        if (MobDataUtil.isOnCooldown(entity)) {
            player.sendMessage(LangManager.get("breed.cooldown"))
            return
        }

        val nearby = entity.getNearbyEntities(5.0, 5.0, 5.0)
            .filterIsInstance<LivingEntity>()
            .filter { it.type == entity.type }
            .filter { MobDataUtil.isFarmMob(it) }
            .filter { MobDataUtil.getGender(it) != gender }
            .filter { MobDataUtil.isMoodFull(it) }
            .filter { !MobDataUtil.isOnCooldown(it) }
            .firstOrNull()

        if (nearby == null) {
            player.sendMessage(LangManager.get("breed.no-partner"))
            return
        }

        player.inventory.itemInMainHand.amount -= 1
        event.isCancelled = true

        MobDataUtil.setBreedCooldown(entity)
        MobDataUtil.setBreedCooldown(nearby)
        MobDataUtil.setMood(entity, config.moodReset)
        MobDataUtil.setMood(nearby, config.moodReset)

        val baby = entity.world.spawnEntity(entity.location, entity.type) as? LivingEntity
        if (baby is Ageable) {
            baby.setBaby()
        }
        if (baby != null) {
            MobDataUtil.initMob(baby)
        }

        player.sendMessage(LangManager.get("breed.success"))
    }
}