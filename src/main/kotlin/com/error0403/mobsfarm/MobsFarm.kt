package com.error0403.mobsfarm

import com.error0403.mobsfarm.config.ConfigManager
import com.error0403.mobsfarm.config.LangManager
import com.error0403.mobsfarm.hook.ItemManager
import com.xbaimiao.easylib.EasyPlugin

@Suppress("unused")
class MobsFarm : EasyPlugin() {

    companion object {
        lateinit var instance: MobsFarm
            private set
        lateinit var configManager: ConfigManager
            private set
    }

    override fun load() {
        instance = this
    }

    override fun enable() {
        saveDefaultConfig()
        LangManager.load()
        ItemManager.init()
        configManager = ConfigManager()
        configManager.load()
        logger.info(LangManager.get("plugin.enabled"))
    }

    override fun disable() {
        logger.info(LangManager.get("plugin.disabled"))
    }

    fun reload() {
        reloadConfig()
        LangManager.load()
        configManager.load()
    }
}
