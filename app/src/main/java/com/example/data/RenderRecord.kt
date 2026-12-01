package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "render_history")
data class RenderRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val sourceLabel: String,
    val styleId: String,
    val styleLabel: String,
    val lightingId: String,
    val lightingLabel: String,
    val materialId: String,
    val materialLabel: String,
    val modelTierId: String,
    val modelTierLabel: String,
    val aspectRatioId: String,
    val resolutionId: String,
    val customPrompt: String,
    val inputImagePath: String,
    val outputImagePath: String,
    val durationMs: Long
)
