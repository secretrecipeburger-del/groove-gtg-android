package app.groove.gtg.ui

import androidx.annotation.DrawableRes
import app.groove.gtg.R

data class WorkoutIconOption(
    val key: String,
    val label: String,
    @DrawableRes val resId: Int
)

object WorkoutIcons {
    val options: List<WorkoutIconOption> = listOf(
        WorkoutIconOption("pushups", "Push-ups", R.drawable.ic_ex_pushups),
        WorkoutIconOption("pullups", "Pull-ups", R.drawable.ic_ex_pullups),
        WorkoutIconOption("chinups", "Chin-ups", R.drawable.ic_ex_chinups),
        WorkoutIconOption("pike_pushups", "Pike", R.drawable.ic_ex_pike_pushups),
        WorkoutIconOption("squats", "Squats", R.drawable.ic_ex_squats),
        WorkoutIconOption("reverse_crunch", "Rev. Crunch", R.drawable.ic_ex_reverse_crunch),
        WorkoutIconOption("hanging_knee_raise", "Knee Raise", R.drawable.ic_ex_hanging_knee_raise),
        WorkoutIconOption("plank", "Plank", R.drawable.ic_ex_plank),
        WorkoutIconOption("custom", "Custom", R.drawable.ic_ex_custom)
    )

    @DrawableRes
    fun resFor(key: String): Int {
        return options.find { it.key == key }?.resId ?: R.drawable.ic_ex_custom
    }
}
