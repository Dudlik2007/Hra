package com.example.dopravce.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.TractionType
import com.example.dopravce.model.TrainSpecification
import com.example.dopravce.model.VehicleKind
import com.example.ui.theme.DispatchTeal

/**
 * Zobrazuje obrázek drážního vozidla s plynulou animací a inteligentním vyhledáváním souborů.
 *
 * Automaticky vyhledává soubory (BMP, PNG, JPG, WEBP, GIF) ve složce assets/trains:
 * - Podporuje přesná ID (spec_810, 810.bmp)
 * - Podporuje zkrácené číselné řady (spec_640p -> 640.png, spec_814_2 -> 814.bmp)
 * - Podporuje víceslovné názvy a přezdívky (Bdmteeo294.gif, bdmtee.bmp, bmz.bmp)
 * - Podporuje GIF soubory načtením prvního snímku
 * Pokud soubor neexistuje, zobrazí propracovaný stylový technický nákres.
 */
@Composable
fun VehicleImage(
    spec: TrainSpecification,
    modifier: Modifier = Modifier,
    height: Int = 110
) {
    val context = LocalContext.current

    val bitmap = remember(spec.id, spec.modelName) {
        val assetManager = context.assets
        var loadedBitmap: android.graphics.Bitmap? = null

        // 1. Zjistit existující soubory v assets/trains
        val existingFiles = try {
            assetManager.list("trains")?.toList() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        // 2. Sestavit klíčová slova k vyhledání
        val cleanId = spec.id.removePrefix("spec_").lowercase()
        val digitsOnly = "\\d+".toRegex().find(cleanId)?.value
        val modelDigits = "\\d+".toRegex().find(spec.modelName)?.value
        val cleanModel = spec.modelName.lowercase().replace(" ", "").replace("-", "").replace(".", "")
        val cleanNick = spec.nickname.lowercase().replace(" ", "_").replace("/", "_")

        val searchKeywords = listOfNotNull(
            spec.id.lowercase(),
            cleanId,
            digitsOnly,
            modelDigits,
            cleanModel,
            cleanNick
        ).distinct()

        // 3. Hledat v existujících souborech shodu
        val matchedFile = existingFiles.firstOrNull { file ->
            val baseName = file.substringBeforeLast(".").lowercase()
            searchKeywords.any { kw ->
                baseName == kw || baseName.startsWith(kw) || kw.startsWith(baseName)
            }
        }

        if (matchedFile != null) {
            try {
                assetManager.open("trains/$matchedFile").use { inputStream ->
                    loadedBitmap = BitmapFactory.decodeStream(inputStream)
                }
            } catch (_: Exception) {
                // pád při dekódování
            }
        }

        // 4. Fallback na přesné názvy a res/drawable
        if (loadedBitmap == null) {
            val extensions = listOf("bmp", "png", "webp", "jpg", "jpeg", "gif")
            for (kw in searchKeywords) {
                for (ext in extensions) {
                    try {
                        assetManager.open("trains/$kw.$ext").use { inputStream ->
                            loadedBitmap = BitmapFactory.decodeStream(inputStream)
                        }
                        if (loadedBitmap != null) break
                    } catch (_: Exception) {
                        // zkoušet dál
                    }
                }
                if (loadedBitmap != null) break
            }
        }

        if (loadedBitmap == null) {
            val drawableId = context.resources.getIdentifier(
                cleanId,
                "drawable",
                context.packageName
            )
            if (drawableId != 0) {
                try {
                    loadedBitmap = BitmapFactory.decodeResource(context.resources, drawableId)
                } catch (_: Exception) {}
            }
        }

        loadedBitmap?.asImageBitmap()
    }

    AnimatedContent(
        targetState = bitmap,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
        label = "vehicle_image_anim"
    ) { currentBitmap ->
        if (currentBitmap != null) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(height.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                DispatchNavy.copy(alpha = 0.85f),
                                Color(0xFF0F172A)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = currentBitmap,
                    contentDescription = spec.modelName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentScale = ContentScale.Fit
                )
            }
        } else {
            // Grafický placeholder
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(height.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                DispatchNavy.copy(alpha = 0.9f),
                                Color(0xFF0B132B)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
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
                            modifier = Modifier.size(36.dp),
                            tint = DispatchTeal
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = when (spec.traction) {
                                TractionType.ELECTRIC -> Icons.Default.ElectricBolt
                                TractionType.DIESEL -> Icons.Default.LocalGasStation
                                TractionType.NONE -> Icons.Default.DirectionsTransit
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spec.modelName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}
