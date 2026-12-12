package com.retrocam.app.model

enum class GalleryAspectOption(
    val label: String,
    val cameraAspectRatio: AspectRatioOption?
) {
    ORIGINAL(label = "元比率", cameraAspectRatio = null),
    RATIO_3_4(label = "3:4", cameraAspectRatio = AspectRatioOption.RATIO_3_4),
    RATIO_1_1(label = "1:1", cameraAspectRatio = AspectRatioOption.RATIO_1_1),
    RATIO_9_16(label = "9:16", cameraAspectRatio = AspectRatioOption.RATIO_9_16),
    RATIO_4_3(label = "4:3", cameraAspectRatio = AspectRatioOption.RATIO_4_3);

    fun resolveRatioFloat(sourceWidth: Int, sourceHeight: Int): Float {
        cameraAspectRatio?.let { return it.ratioFloat }
        if (sourceWidth <= 0 || sourceHeight <= 0) return AspectRatioOption.DEFAULT.ratioFloat
        return sourceWidth.toFloat() / sourceHeight.toFloat()
    }

    companion object {
        val DEFAULT: GalleryAspectOption = ORIGINAL
    }
}
