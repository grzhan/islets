package dev.goldpulse

import android.content.res.Configuration
import android.content.SharedPreferences
import androidx.compose.runtime.*

internal enum class Appearance(val label:String) {
    System("跟随系统"), Light("浅色"), Dark("深色");

    fun resolve(systemDark:Boolean):Palette = when(this) {
        System -> if(systemDark) Palette.Dark else Palette.Light
        Light -> Palette.Light
        Dark -> Palette.Dark
    }
}

internal class AppearanceState(private val prefs:SharedPreferences, config:Configuration) {
    var mode by mutableStateOf(Appearance.entries.firstOrNull { it.name==prefs.getString("appearance",null) } ?: Appearance.System)
        private set
    var systemDark by mutableStateOf(config.isNightModeActive)
        private set
    val colors get()=mode.resolve(systemDark)

    fun update(config:Configuration) { systemDark=config.isNightModeActive }
    fun select(value:Appearance) {
        mode=value
        prefs.edit().putString("appearance",value.name).apply()
    }
}

// A single immutable palette per render, including previews on background threads.
internal class Palette private constructor(val dark:Boolean) {
    companion object {
        val Light=Palette(false)
        val Dark=Palette(true)
    }

    fun tone(light:String,night:String)=col(if(dark)night else light)
    val primaryText=tone("212328","F0F1F3")
    val secondaryText=tone("41464D","C3C6CC")
    val quietText=tone("5A6066","A6ABB3")
    val onAccent=tone("FAFBFC","1C1E22")
    val paper=tone("ECEDEF","303237")
    val porcelain=tone("D9DBDE","1D1F23")
    val buttonFill=tone("73FFFFFF","1DFFFFFF")
    val selectedFill=tone("303238","DCDFE4")
    val rim=tone("A6FFFFFF","38FFFFFF")
    val divider=tone("30292C32","33FFFFFF")
    val actionInk=tone("125BA8","89C5FF")
    val blueInk=tone("234EB2","A2BFFF")
    val warmInk=tone("96360D","FFAE78")
    val sunFill=tone("FF8B45","FF914E")
    val alertInk=tone("AC3830","FF9B91")
    val goldTint=tone("86500A","FFCB7F")
    val rising=tone("00654F","65E7C2")
    val falling=tone("A9253C","FF95A5")
    val onSun=col("212328")
    val skyLight=col("FAFBFC")
    val skyDark=col("212328")
    fun skyLabel(day:Boolean)=if(day && !dark)skyDark else skyLight
    val rails=listOf(tone("006572","77D9DC"),blueInk,warmInk)
}
