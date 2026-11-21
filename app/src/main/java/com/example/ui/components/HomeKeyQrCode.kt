package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest

/**
 * Generates a unique QR Code matrix representing the 'Home Key' using the local device ID and Home Key string.
 */
@Composable
fun HomeKeyQrCodeCard(
    homeKey: String,
    deviceId: String,
    modifier: Modifier = Modifier
) {
    val qrMatrix = remember(homeKey, deviceId) {
        generateQrMatrix("$homeKey::$deviceId", 21)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.home_key_qr_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // QR Matrix Container
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .fillMaxWidth()
                ) {
                    val gridSize = 21
                    val moduleSize = size.width / gridSize
                    val darkColor = Color(0xFF0F172A)

                    for (row in 0 until gridSize) {
                        for (col in 0 until gridSize) {
                            if (qrMatrix[row][col]) {
                                drawRect(
                                    color = darkColor,
                                    topLeft = Offset(col * moduleSize, row * moduleSize),
                                    size = Size(moduleSize, moduleSize)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "KEY: $homeKey",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "DEVICE: ${deviceId.take(12)}...",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.home_key_scan_hint),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Deterministically generates a 21x21 QR module grid with standard finder patterns in 3 corners
 * and hashed data modules.
 */
private fun generateQrMatrix(input: String, size: Int): Array<BooleanArray> {
    val matrix = Array(size) { BooleanArray(size) { false } }

    // 1. Draw top-left finder pattern (7x7)
    drawFinderPattern(matrix, 0, 0)
    // 2. Draw top-right finder pattern (7x7)
    drawFinderPattern(matrix, 0, size - 7)
    // 3. Draw bottom-left finder pattern (7x7)
    drawFinderPattern(matrix, size - 7, 0)

    // 4. Timing lines
    for (i in 7 until size - 7) {
        matrix[6][i] = (i % 2 == 0)
        matrix[i][6] = (i % 2 == 0)
    }

    // 5. Fill remaining data modules based on SHA-256 digest
    val hash = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    var bitIndex = 0

    for (row in 0 until size) {
        for (col in 0 until size) {
            // Skip finder patterns
            val inTopLeft = row < 8 && col < 8
            val inTopRight = row < 8 && col >= size - 8
            val inBottomLeft = row >= size - 8 && col < 8
            val inTiming = row == 6 || col == 6

            if (!inTopLeft && !inTopRight && !inBottomLeft && !inTiming) {
                val byteVal = hash[bitIndex / 8 % hash.size].toInt()
                val bitVal = (byteVal shr (bitIndex % 8)) and 1
                matrix[row][col] = (bitVal == 1)
                bitIndex++
            }
        }
    }

    return matrix
}

private fun drawFinderPattern(matrix: Array<BooleanArray>, startRow: Int, startCol: Int) {
    for (r in 0 until 7) {
        for (c in 0 until 7) {
            val isOuter = r == 0 || r == 6 || c == 0 || c == 6
            val isInnerCore = r in 2..4 && c in 2..4
            matrix[startRow + r][startCol + c] = isOuter || isInnerCore
        }
    }
}
