package com.snehonir.lipirx.domain.model

import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.strategy_cloud_only_desc
import com.snehonir.lipirx.resources.strategy_cloud_only_explanation
import com.snehonir.lipirx.resources.strategy_cloud_only_name
import com.snehonir.lipirx.resources.strategy_hybrid_fallback_desc
import com.snehonir.lipirx.resources.strategy_hybrid_fallback_explanation
import com.snehonir.lipirx.resources.strategy_hybrid_fallback_name
import com.snehonir.lipirx.resources.strategy_on_device_first_desc
import com.snehonir.lipirx.resources.strategy_on_device_first_explanation
import com.snehonir.lipirx.resources.strategy_on_device_first_name
import com.snehonir.lipirx.resources.strategy_on_device_only_desc
import com.snehonir.lipirx.resources.strategy_on_device_only_explanation
import com.snehonir.lipirx.resources.strategy_on_device_only_name
import org.jetbrains.compose.resources.StringResource

/**
 * On-device vs Cloud execution strategies for AI pipeline processing.
 *
 * @property id Identifier string.
 * @property displayNameRes Localized strategy name string resource.
 * @property descriptionRes Localized brief description string resource.
 * @property explanationRes Localized detailed explanation string resource.
 */
enum class OnDeviceStrategy(
    val id: String,
    val displayNameRes: StringResource,
    val descriptionRes: StringResource,
    val explanationRes: StringResource
) {
    HYBRID_FALLBACK(
        id = "hybrid_fallback",
        displayNameRes = Res.string.strategy_hybrid_fallback_name,
        descriptionRes = Res.string.strategy_hybrid_fallback_desc,
        explanationRes = Res.string.strategy_hybrid_fallback_explanation,
    ),
    ON_DEVICE_FIRST(
        id = "on_device_first",
        displayNameRes = Res.string.strategy_on_device_first_name,
        descriptionRes = Res.string.strategy_on_device_first_desc,
        explanationRes = Res.string.strategy_on_device_first_explanation,
    ),
    ON_DEVICE_ONLY(
        id = "on_device_only",
        displayNameRes = Res.string.strategy_on_device_only_name,
        descriptionRes = Res.string.strategy_on_device_only_desc,
        explanationRes = Res.string.strategy_on_device_only_explanation,
    ),
    CLOUD_ONLY(
        id = "cloud_only",
        displayNameRes = Res.string.strategy_cloud_only_name,
        descriptionRes = Res.string.strategy_cloud_only_desc,
        explanationRes = Res.string.strategy_cloud_only_explanation,
    );

    companion object {
        val ALL: List<OnDeviceStrategy> = entries.toList()

        fun fromId(id: String): OnDeviceStrategy =
            entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: HYBRID_FALLBACK
    }
}
