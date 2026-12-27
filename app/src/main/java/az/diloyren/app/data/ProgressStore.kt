package az.diloyren.app.data

import android.content.Context

class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("diloyren_progress", Context.MODE_PRIVATE)

    fun getXp(): Int = prefs.getInt("xp", 0)

    fun addXp(amount: Int) {
        val current = getXp()
        prefs.edit().putInt("xp", current + amount).apply()
    }

    fun getCompletedModuleIds(): Set<String> {
        return prefs.getStringSet("completed_modules", emptySet())?.toSet() ?: emptySet()
    }

    fun markModuleCompleted(moduleId: String, xpReward: Int) {
        val current = getCompletedModuleIds().toMutableSet()
        if (!current.contains(moduleId)) {
            current.add(moduleId)
            prefs.edit().putStringSet("completed_modules", current).apply()
            addXp(xpReward)
        }
    }

    fun resetProgress() {
        prefs.edit().clear().apply()
    }
}
