package com.fallow.app

/** Shared stage copy for Home, the Today card, the log, the notification, and the widget. */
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
}
