package com.example.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.ai.AnimationScene
import com.example.ai.AnimationSpec
import com.example.ai.InteractiveAppSpec
import com.example.ai.Model3DSpec
import com.example.ai.Primitive3D
import com.example.ai.UiLayoutSpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object GalleryPayloadCodec {

    fun encodeBitmapThumbnail(bitmap: Bitmap, maxDim: Int = 420): String {
        val ratio = minOf(
            maxDim.toFloat() / bitmap.width.coerceAtLeast(1),
            maxDim.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeBitmapThumbnail(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun encodeModel3D(spec: Model3DSpec): String {
        val arr = JSONArray()
        spec.primitives.forEach { p ->
            arr.put(
                JSONObject()
                    .put("label", p.label)
                    .put("shape", p.shape)
                    .put("x", p.x.toDouble())
                    .put("y", p.y.toDouble())
                    .put("z", p.z.toDouble())
                    .put("sx", p.sx.toDouble())
                    .put("sy", p.sy.toDouble())
                    .put("sz", p.sz.toDouble())
                    .put("colorHex", p.colorHex)
            )
        }
        return JSONObject()
            .put("type", "MODEL_3D")
            .put("title", spec.title)
            .put("summary", spec.summary)
            .put("primitives", arr)
            .toString()
    }

    fun decodeModel3D(jsonStr: String?): Model3DSpec? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(jsonStr)
            if (obj.optString("type") != "MODEL_3D") return null
            val arr = obj.getJSONArray("primitives")
            val primitives = (0 until arr.length()).map { idx ->
                val p = arr.getJSONObject(idx)
                Primitive3D(
                    label = p.optString("label", "Part ${idx + 1}"),
                    shape = p.optString("shape", "CUBE"),
                    x = p.optDouble("x", 0.0).toFloat(),
                    y = p.optDouble("y", 0.0).toFloat(),
                    z = p.optDouble("z", 0.0).toFloat(),
                    sx = p.optDouble("sx", 1.0).toFloat(),
                    sy = p.optDouble("sy", 1.0).toFloat(),
                    sz = p.optDouble("sz", 1.0).toFloat(),
                    colorHex = p.optString("colorHex", "#22D3EE")
                )
            }
            Model3DSpec(
                title = obj.optString("title", "3D Asset"),
                summary = obj.optString("summary", ""),
                primitives = primitives
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeAnimation(spec: AnimationSpec): String {
        val arr = JSONArray()
        spec.scenes.forEach { s ->
            arr.put(
                JSONObject()
                    .put("headline", s.headline)
                    .put("caption", s.caption)
                    .put("shapeType", s.shapeType)
                    .put("motionType", s.motionType)
                    .put("primaryHex", s.primaryHex)
                    .put("accentHex", s.accentHex)
                    .put("durationMs", s.durationMs)
                    .put("particleCount", s.particleCount)
            )
        }
        return JSONObject()
            .put("type", "VIDEO")
            .put("title", spec.title)
            .put("fps", spec.fps)
            .put("bgColorHex", spec.bgColorHex)
            .put("scenes", arr)
            .toString()
    }

    fun decodeAnimation(jsonStr: String?): AnimationSpec? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(jsonStr)
            if (obj.optString("type") != "VIDEO") return null
            val arr = obj.getJSONArray("scenes")
            val scenes = (0 until arr.length()).map { idx ->
                val s = arr.getJSONObject(idx)
                AnimationScene(
                    headline = s.optString("headline", "Scene ${idx + 1}"),
                    caption = s.optString("caption", ""),
                    shapeType = s.optString("shapeType", "PULSE"),
                    motionType = s.optString("motionType", "PULSE"),
                    primaryHex = s.optString("primaryHex", "#4F46E5"),
                    accentHex = s.optString("accentHex", "#22D3EE"),
                    durationMs = s.optInt("durationMs", 2500),
                    particleCount = s.optInt("particleCount", 12)
                )
            }
            if (scenes.isEmpty()) return null
            AnimationSpec(
                title = obj.optString("title", "Motion Reel"),
                fps = obj.optInt("fps", 30),
                bgColorHex = obj.optString("bgColorHex", "#090C1E"),
                scenes = scenes
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeUiLayout(spec: UiLayoutSpec): String =
        JSONObject()
            .put("type", "UI_LAYOUT")
            .put("title", spec.title)
            .put("summary", spec.summary)
            .put("htmlPreview", spec.htmlPreview)
            .put("composeSnippet", spec.composeSnippet)
            .toString()

    fun decodeUiLayout(jsonStr: String?): UiLayoutSpec? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(jsonStr)
            if (obj.optString("type") != "UI_LAYOUT") return null
            UiLayoutSpec(
                title = obj.optString("title", "UI Design"),
                summary = obj.optString("summary", ""),
                htmlPreview = obj.optString("htmlPreview", ""),
                composeSnippet = obj.optString("composeSnippet", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeInteractiveApp(spec: InteractiveAppSpec): String =
        JSONObject()
            .put("type", "MINI_APP")
            .put("title", spec.title)
            .put("instructions", spec.instructions)
            .put("htmlApp", spec.htmlApp)
            .toString()

    fun decodeInteractiveApp(jsonStr: String?): InteractiveAppSpec? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(jsonStr)
            if (obj.optString("type") != "MINI_APP") return null
            InteractiveAppSpec(
                title = obj.optString("title", "Mini App"),
                instructions = obj.optString("instructions", ""),
                htmlApp = obj.optString("htmlApp", "")
            )
        } catch (_: Exception) {
            null
        }
    }
}
