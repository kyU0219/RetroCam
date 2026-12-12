package com.retrocam.app.model

enum class CompositionGuide(
    val displayName: String,
    val shortName: String,
    val angleLabel: String?
) {
    NONE(
        displayName = "なし",
        shortName = "なし",
        angleLabel = null
    ),
    RULE_OF_THIRDS(
        displayName = "三分割法",
        shortName = "三分割",
        angleLabel = "アイレベル / 基本構図"
    ),
    GOLDEN_RATIO(
        displayName = "黄金比",
        shortName = "黄金比",
        angleLabel = "アイレベル / 黄金バランス"
    ),
    SINGLE_POINT(
        displayName = "1点構図",
        shortName = "1点",
        angleLabel = "ハイアングル / 主役集中"
    ),
    TWO_POINT(
        displayName = "2点構図",
        shortName = "2点",
        angleLabel = "アイレベル / 対比・ペア"
    ),
    TRIANGLE(
        displayName = "三角構図",
        shortName = "三角",
        angleLabel = "ハイアングル / 安定感・静物"
    ),
    VANISHING_POINT(
        displayName = "消点構図",
        shortName = "消点",
        angleLabel = "ロー〜アイレベル / 奥行き"
    ),
    TWO_THIRDS(
        displayName = "2/3三分割",
        shortName = "2/3分割",
        angleLabel = "アイレベル / 2:1 比率"
    );

    companion object {
        val DEFAULT: CompositionGuide = NONE
        const val GOLDEN_LOWER: Float = 0.382f
        const val GOLDEN_UPPER: Float = 0.618f
        const val MIN_OPACITY: Float = 0.15f
        const val MAX_OPACITY: Float = 1.0f
        const val DEFAULT_OPACITY: Float = 0.65f

        fun clampOpacity(opacity: Float): Float {
            if (!opacity.isFinite()) return DEFAULT_OPACITY
            return opacity.coerceIn(MIN_OPACITY, MAX_OPACITY)
        }
    }
}
