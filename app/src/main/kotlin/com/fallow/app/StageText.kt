package com.fallow.app

/** Shared stage and mood copy for Timer, History, Insights, notifications, and widget. */
object StageText {
    fun title(stage: FastStage): Int = when (stage) {
        FastStage.Anabolic -> R.string.stage_anabolic
        FastStage.Catabolic -> R.string.stage_catabolic
        FastStage.Ketogenic -> R.string.stage_ketogenic
        FastStage.DeepKetogenic -> R.string.stage_deep
    }

    fun body(stage: FastStage): Int = when (stage) {
        FastStage.Anabolic -> R.string.stage_anabolic_body
        FastStage.Catabolic -> R.string.stage_catabolic_body
        FastStage.Ketogenic -> R.string.stage_ketogenic_body
        FastStage.DeepKetogenic -> R.string.stage_deep_body
    }

    fun range(stage: FastStage): Int = when (stage) {
        FastStage.Anabolic -> R.string.stage_range_anabolic
        FastStage.Catabolic -> R.string.stage_range_catabolic
        FastStage.Ketogenic -> R.string.stage_range_ketogenic
        FastStage.DeepKetogenic -> R.string.stage_range_deep
    }

    fun moodLabel(mood: FastMood): Int = when (mood) {
        FastMood.Struggled -> R.string.mood_struggled
        FastMood.Tough -> R.string.mood_tough
        FastMood.Okay -> R.string.mood_okay
        FastMood.Good -> R.string.mood_good
        FastMood.Great -> R.string.mood_great
    }
}
