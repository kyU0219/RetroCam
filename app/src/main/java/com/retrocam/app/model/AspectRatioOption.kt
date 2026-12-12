package com.retrocam.app.model

enum class AspectRatioOption(
    val label: String,
    val widthRatio: Int,
    val heightRatio: Int
) {
    RATIO_3_4(label = "3:4", widthRatio = 3, heightRatio = 4),
    RATIO_1_1(label = "1:1", widthRatio = 1, heightRatio = 1),
    RATIO_9_16(label = "9:16", widthRatio = 9, heightRatio = 16),
    RATIO_4_3(label = "4:3", widthRatio = 4, heightRatio = 3);

    val ratioFloat: Float
        get() = widthRatio.toFloat() / heightRatio.toFloat()

    companion object {
        val DEFAULT: AspectRatioOption = RATIO_3_4
    }
}
