package com.error0403.mobsfarm.config

import com.xbaimiao.easylib.chat.BuiltInConfiguration

object LangManager {

    private lateinit var lang: BuiltInConfiguration

    fun load() {
        lang = BuiltInConfiguration("lang.yml")
    }

    fun get(key: String, vararg args: Any): String {
        var text = lang.getString(key) ?: key
        args.forEachIndexed { index, arg ->
            text = text.replace("{$index}", arg.toString())
        }
        return text
    }
}
