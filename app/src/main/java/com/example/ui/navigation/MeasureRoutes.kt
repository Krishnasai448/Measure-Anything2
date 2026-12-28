package com.example.ui.navigation

object MeasureRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val COMPATIBILITY = "compatibility"
    const val HOME = "home"
    const val QUICK_MEASURE = "measure/QUICK"
    const val OBJECT_MEASURE = "measure/OBJECT"
    const val HEIGHT_MEASURE = "measure/HEIGHT"
    const val ROOM_MEASURE = "measure/ROOM"
    const val AREA_MEASURE = "measure/AREA"
    const val CONVERTER = "converter"
    const val HISTORY = "history"
    const val DETAILS = "details/{measurementId}"
    const val SETTINGS = "settings"
    const val HELP = "help"

    fun details(id: Long): String = "details/$id"
    fun measureForMode(modeId: String): String = "measure/$modeId"
}
