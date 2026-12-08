package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Curtains
import androidx.compose.material.icons.rounded.DryCleaning
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Iron
import androidx.compose.material.icons.rounded.KingBed
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.RollerShades
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Snowshoeing
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ServiceCategory

data class ServiceVisualStyle(
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color
)

object ServiceIconMapper {
    fun resolve(iconKey: String, category: ServiceCategory): ServiceVisualStyle {
        val icon = when (iconKey.lowercase()) {
            "dry_cleaning" -> Icons.Rounded.LocalLaundryService
            "iron" -> Icons.Rounded.Iron
            "steam" -> Icons.Rounded.Iron
            "fold" -> Icons.Rounded.DryCleaning
            "bolt" -> Icons.Rounded.Bolt
            "bed" -> Icons.Rounded.Bed
            "bedcover" -> Icons.Rounded.KingBed
            "carpet" -> Icons.Rounded.Weekend
            "shirt" -> Icons.Rounded.Checkroom
            "pants" -> Icons.Rounded.DryCleaning
            "suit" -> Icons.Rounded.Checkroom
            "jacket" -> Icons.Rounded.Checkroom
            "sheet" -> Icons.Rounded.Bed
            "doll" -> Icons.Rounded.Toys
            "shoes" -> Icons.Rounded.Snowshoeing
            "bag" -> Icons.Rounded.Backpack
            "curtain" -> Icons.Rounded.Curtains
            "hanger" -> Icons.Rounded.DryCleaning
            "sparkle" -> Icons.Rounded.AutoAwesome
            "clean" -> Icons.Rounded.CleaningServices
            "delivery" -> Icons.Rounded.LocalShipping
            "package" -> Icons.Rounded.Inventory2
            else -> Icons.Rounded.LocalLaundryService
        }

        val (bg, tint) = when (category) {
            ServiceCategory.KILOAN -> Color(0xFFFCE7F0) to Color(0xFFDF1D61)
            ServiceCategory.SATUAN -> Color(0xFFE0F2FE) to Color(0xFF0284C7)
            ServiceCategory.EXPRESS -> Color(0xFFFEF3C7) to Color(0xFFD97706)
            ServiceCategory.TAMBAHAN -> Color(0xFFDCFCE7) to Color(0xFF059669)
            ServiceCategory.ALL -> Color(0xFFF3E8FF) to Color(0xFF7C3AED)
        }
        return ServiceVisualStyle(icon = icon, containerColor = bg, iconTint = tint)
    }
}
