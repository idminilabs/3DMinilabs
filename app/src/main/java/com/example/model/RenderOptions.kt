package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class RenderStyle(
    val id: String,
    val label: String,
    val shortHint: String,
    val promptDirective: String
) {
    STUDIO_PHOTOREAL(
        id = "studio_photoreal",
        label = "Fotorealistis",
        shortHint = "PBR & Ray-Tracing Alami",
        promptDirective = "ultra-photorealistic 3D physical render, Octane Render & Unreal Engine 5 path-tracing quality, physically accurate PBR shaders, crisp reflections, subtle ambient occlusion, natural micro-surface imperfections"
    ),
    ARCHVIZ_EXTERIOR(
        id = "archviz_exterior",
        label = "Arsitektur",
        shortHint = "ArchViz Eksterior Real",
        promptDirective = "architectural visualization photography (ArchViz), V-Ray & Corona Renderer quality, realistic sky dome, lush botanical landscaping, crisp architectural glass reflections, natural weathering on concrete and stone"
    ),
    LUXURY_INTERIOR(
        id = "luxury_interior",
        label = "Interior",
        shortHint = "Ruang Mewah & Hangat",
        promptDirective = "high-end interior architectural photography, warm global illumination, realistic wood grain, polished stone veining, soft fabric folds, natural window light bounce, editorial Architectural Digest style"
    ),
    CINEMATIC_DRAMATIC(
        id = "cinematic_dramatic",
        label = "Sinematik",
        shortHint = "Volumetrik & Moody",
        promptDirective = "cinematic photorealistic 3D film still, volumetric god rays, atmospheric depth, dramatic rim lighting, shallow depth of field, anamorphic lens character, rich tonal contrast"
    ),
    COMMERCIAL_PRODUCT(
        id = "commercial_product",
        label = "Produk 3D",
        shortHint = "Makro Studio Komersial",
        promptDirective = "commercial macro product photography, seamless studio cyclorama, precision specular highlights, crisp anodized metal and soft-touch polymers, clean studio reflections, sharp focal plane"
    )
}

enum class LightingPreset(
    val id: String,
    val label: String,
    val promptDirective: String
) {
    GOLDEN_HOUR(
        id = "golden_hour",
        label = "Golden Hour",
        promptDirective = "warm low-angle golden hour sunlight casting long soft shadows and rich amber highlights"
    ),
    STUDIO_SOFTBOX(
        id = "studio_softbox",
        label = "Studio Softbox",
        promptDirective = "balanced three-point studio softbox lighting with smooth specular gradients and clean fill shadows"
    ),
    NATURAL_OVERCAST(
        id = "natural_overcast",
        label = "Alami Sejuk",
        promptDirective = "soft diffused natural daylight from an overcast sky with accurate soft ambient occlusion"
    ),
    WINDOW_BOUNCE(
        id = "window_bounce",
        label = "Cahaya Jendela",
        promptDirective = "directional natural daylight streaming through side windows with warm interior bounce illumination"
    ),
    NIGHT_NEON(
        id = "night_neon",
        label = "Malam & Aksentuasi",
        promptDirective = "evening blue-hour twilight combined with warm architectural LED accents and subtle cool rim light"
    )
}

enum class MaterialPreset(
    val id: String,
    val label: String,
    val promptDirective: String
) {
    AUTO_FROM_SCENE(
        id = "auto",
        label = "Otomatis AI",
        promptDirective = "context-appropriate realistic materials inferred from each surface and object in the base geometry"
    ),
    CONCRETE_GLASS(
        id = "concrete_glass",
        label = "Beton & Kaca",
        promptDirective = "board-formed architectural concrete, low-iron reflective glass panels, matte dark anodized aluminum frames"
    ),
    WOOD_MARBLE(
        id = "wood_marble",
        label = "Kayu & Marmer",
        promptDirective = "warm natural oak timber planks, honed Calacatta marble veining, brushed brass hardware accents"
    ),
    BRUSHED_METAL(
        id = "brushed_metal",
        label = "Logam & Karbon",
        promptDirective = "precision CNC brushed titanium, satin bead-blasted aluminum, subtle woven carbon fiber, anti-reflective glass"
    ),
    FABRIC_LEATHER(
        id = "fabric_leather",
        label = "Kain & Kulit",
        promptDirective = "tactile bouclé upholstery, supple full-grain aniline leather, warm matte ceramic and natural linen textures"
    )
}

enum class RenderModelTier(
    val id: String,
    val label: String,
    val badge: String,
    val modelName: String,
    val description: String
) {
    EFFICIENT(
        id = "efficient",
        label = "Cloud Efisien",
        badge = "Cepat",
        modelName = "gemini-nano-banana-2.1",
        description = "Pemrosesan cloud cepat & hemat kuota"
    ),
    STUDIO_PRO(
        id = "studio_pro",
        label = "Studio Pro",
        badge = "Detail Ultra",
        modelName = "gemini-3-pro-image",
        description = "Kualitas tekstur & pencahayaan maksimal"
    )
}

enum class AspectRatioOption(
    val id: String,
    val label: String,
    val ratioValue: Float
) {
    SQUARE_1_1("1:1", "1:1", 1f),
    LANDSCAPE_4_3("4:3", "4:3", 4f / 3f),
    LANDSCAPE_16_9("16:9", "16:9", 16f / 9f),
    PORTRAIT_3_4("3:4", "3:4", 3f / 4f),
    PORTRAIT_9_16("9:16", "9:16", 9f / 16f)
}

enum class ResolutionOption(
    val id: String,
    val label: String
) {
    RES_1K("1K", "1K (1024px)"),
    RES_2K("2K", "2K (2048px)")
}

data class SampleScene(
    val id: String,
    val title: String,
    val category: String,
    @DrawableRes val drawableRes: Int,
    val suggestedStyle: RenderStyle,
    val suggestedLighting: LightingPreset,
    val suggestedMaterial: MaterialPreset,
    val suggestedAspectRatio: AspectRatioOption
)

object SampleScenes {
    val items = listOf(
        SampleScene(
            id = "villa_clay",
            title = "Vila Modern (Clay 3D)",
            category = "Arsitektur",
            drawableRes = R.drawable.img_sample_villa_clay,
            suggestedStyle = RenderStyle.ARCHVIZ_EXTERIOR,
            suggestedLighting = LightingPreset.GOLDEN_HOUR,
            suggestedMaterial = MaterialPreset.CONCRETE_GLASS,
            suggestedAspectRatio = AspectRatioOption.LANDSCAPE_4_3
        ),
        SampleScene(
            id = "interior_blockout",
            title = "Ruang Tamu (Blockout)",
            category = "Interior",
            drawableRes = R.drawable.img_sample_interior_blockout,
            suggestedStyle = RenderStyle.LUXURY_INTERIOR,
            suggestedLighting = LightingPreset.WINDOW_BOUNCE,
            suggestedMaterial = MaterialPreset.WOOD_MARBLE,
            suggestedAspectRatio = AspectRatioOption.LANDSCAPE_4_3
        ),
        SampleScene(
            id = "product_mesh",
            title = "Headphone (Mesh CAD)",
            category = "Produk 3D",
            drawableRes = R.drawable.img_sample_product_mesh,
            suggestedStyle = RenderStyle.COMMERCIAL_PRODUCT,
            suggestedLighting = LightingPreset.STUDIO_SOFTBOX,
            suggestedMaterial = MaterialPreset.BRUSHED_METAL,
            suggestedAspectRatio = AspectRatioOption.SQUARE_1_1
        )
    )
}

data class SceneAnalysisResult(
    val detectedSubject: String,
    val baseInputType: String,
    val recommendedPrompt: String,
    val recommendedStyleId: String,
    val recommendedLightingId: String,
    val recommendedMaterialId: String
)
