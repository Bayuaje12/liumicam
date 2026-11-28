package com.liumicam.feature.editor.model

enum class FilterType(val label: String) {
    NATURAL("Natural"), VIVID("Vivid"), CINEMATIC("Cinematic"), VINTAGE("Vintage"),
    WARM("Warm"), COOL("Cool"), SOFT("Soft"), MONO("Mono"), NIGHT("Night")
}

enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Free", null), R1_1("1:1", 1f), R4_3("4:3", 4f/3f), R16_9("16:9", 16f/9f), R9_16("9:16", 9f/16f)
}

data class Adjustments(
    val brightness: Float = 0f,   // -1..1
    val contrast: Float = 0f,     // -1..1
    val saturation: Float = 0f,   // -1..1
    val temperature: Float = 0f,  // -1..1
    val tint: Float = 0f,         // -1..1
    val highlights: Float = 0f,   // -1..1
    val shadows: Float = 0f,      // -1..1
    val sharpness: Float = 0f,    // 0..1
    val vignette: Float = 0f,     // 0..1
    val blur: Float = 0f          // 0..1
)

data class EditorState(
    val adjustments: Adjustments = Adjustments(),
    val filter: FilterType = FilterType.NATURAL,
    val filterIntensity: Int = 100,
    val cropAspect: CropAspect = CropAspect.FREE,
    val rotationDegrees: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false
)
