package com.example.dopravce.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.dopravce.model.TractionType
import com.example.dopravce.model.TrainSpecification
import com.example.dopravce.model.VehicleKind

/**
 * Zobrazuje obrázek vozidla.
 * Automaticky vyhledává soubory (BMP, PNG, JPG, WEBP) ve složkách:
 * 1. assets/trains/<spec_id>.bmp (např. spec_810.bmp, 810.bmp, bardotka.bmp)
 * 2. res/drawable/<spec_id>
 * Pokud žádný obrázek není nahrán, zobrazí elegantní placeholder s ikonou dle typu pohonu a trakce.
 */
@Composable
fun VehicleImage(
    spec: TrainSpecification,
    modifier: Modifier = Modifier,
    height: Int = 110
) {
    val context = LocalContext.current

    // Zkusíme načíst bitmapu z assets nebo drawable
    val bitmap = remember(spec.id) {
        val assetManager = context.assets
        val possibleNames = listOf(
            "${spec.id}.bmp",
            "${spec.id}.png",
            "${spec.id}.webp",
            "${spec.id}.jpg",
            "${spec.id.removePrefix("spec_")}.bmp",
            "${spec.id.removePrefix("spec_")}.png",
            "${spec.nickname.lowercase().replace(" ", "_").replace("/", "_")}.bmp",
            "${spec.nickname.lowercase().replace(" ", "_").replace("/", "_")}.png"
        )

        var loadedBitmap: android.graphics.Bitmap? = null

        // 1. Zkusit načíst z assets/trains/
        for (name in possibleNames) {
            try {
                assetManager.open("trains/$name").use { inputStream ->
                    loadedBitmap = BitmapFactory.decodeStream(inputStream)
                }
                if (loadedBitmap != null) break
            } catch (_: Exception) {
                // soubor neexistuje, zkoušíme další
            }
        }

        // 2. Pokud není v assets, zkusit res/drawable
        if (loadedBitmap == null) {
            val drawableId = context.resources.getIdentifier(
                spec.id.lowercase(),
                "drawable",
                context.packageName
            )
            if (drawableId != 0) {
                try {
                    loadedBitmap = BitmapFactory.decodeResource(context.resources, drawableId)
                } catch (_: Exception) {
                    // ignorovat
                }
            }
        }

        loadedBitmap?.asImageBitmap()
    }

    if (bitmap != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = spec.modelName,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentScale = ContentScale.Fit
            )
        }
    } else {
        // Grafický placeholder
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                val icon = when (spec.kind) {
                    VehicleKind.LOCOMOTIVE -> Icons.Default.Train
                    VehicleKind.UNIT -> Icons.Default.DirectionsTransit
                    VehicleKind.PASSENGER_CAR -> Icons.Default.DirectionsTransit
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (spec.traction == TractionType.ELECTRIC) Icons.Default.ElectricBolt else Icons.Default.LocalGasStation,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
