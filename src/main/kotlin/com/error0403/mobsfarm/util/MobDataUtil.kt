package com.error0403.mobsfarm.util

import com.error0403.mobsfarm.MobsFarm
import com.error0403.mobsfarm.config.LangManager
import org.bukkit.NamespacedKey
import org.bukkit.entity.LivingEntity
import org.bukkit.persistence.PersistentDataType

object MobDataUtil {

    private val GENDER_KEY by lazy { NamespacedKey(MobsFarm.instance, "gender") }
    private val MOOD_KEY by lazy { NamespacedKey(MobsFarm.instance, "mood") }
    private val BREED_COOLDOWN_KEY by lazy { NamespacedKey(MobsFarm.instance, "breed_cooldown") }

    enum class Gender(val symbol: String) {
        MALE("♂"),
        FEMALE("♀");
    }

    fun initMob(entity: LivingEntity) {
        val pdc = entity.persistentDataContainer
        if (pdc.has(GENDER_KEY, PersistentDataType.STRING)) return

        val gender = if (Math.random() < 0.5) Gender.MALE else Gender.FEMALE
        pdc.set(GENDER_KEY, PersistentDataType.STRING, gender.name)
        pdc.set(MOOD_KEY, PersistentDataType.INTEGER, MobsFarm.configManager.defaultMood)

        updateDisplayName(entity)
    }

    fun getGender(entity: LivingEntity): Gender? {
        val value = entity.persistentDataContainer.get(GENDER_KEY, PersistentDataType.STRING) ?: return null
        return try { Gender.valueOf(value) } catch (e: IllegalArgumentException) { null }
    }

    fun getMood(entity: LivingEntity): Int {
        return entity.persistentDataContainer.get(MOOD_KEY, PersistentDataType.INTEGER) ?: 0
    }

    fun setMood(entity: LivingEntity, mood: Int) {
        val clamped = mood.coerceIn(0, MobsFarm.configManager.maxMood)
        entity.persistentDataContainer.set(MOOD_KEY, PersistentDataType.INTEGER, clamped)
        updateDisplayName(entity)
    }

    fun addMood(entity: LivingEntity, amount: Int) {
        setMood(entity, getMood(entity) + amount)
    }

    fun isMoodFull(entity: LivingEntity): Boolean {
        return getMood(entity) >= MobsFarm.configManager.maxMood
    }

    fun isOnCooldown(entity: LivingEntity): Boolean {
        val cooldownEnd = entity.persistentDataContainer.get(BREED_COOLDOWN_KEY, PersistentDataType.LONG) ?: return false
        return System.currentTimeMillis() < cooldownEnd
    }

    fun setBreedCooldown(entity: LivingEntity) {
        val cooldownMs = MobsFarm.configManager.breedCooldown * 1000L
        entity.persistentDataContainer.set(
            BREED_COOLDOWN_KEY, PersistentDataType.LONG,
            System.currentTimeMillis() + cooldownMs
        )
    }

    fun isFarmMob(entity: LivingEntity): Boolean {
        return entity.persistentDataContainer.has(GENDER_KEY, PersistentDataType.STRING)
    }

    private fun updateDisplayName(entity: LivingEntity) {
        val gender = getGender(entity) ?: return
        val mood = getMood(entity)
        val maxMood = MobsFarm.configManager.maxMood
        val genderDisplay = MobsFarm.configManager.getGenderSymbol(gender)
        val typeName = entity.type.name.lowercase().replaceFirstChar { it.uppercase() }

        entity.customName = LangManager.get("mob-display-name", genderDisplay, typeName, mood, maxMood)
        entity.isCustomNameVisible = true
    }
}