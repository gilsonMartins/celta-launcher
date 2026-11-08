package com.celta.launcher.ui.dialogs

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.templates.AutomotiveModalDialogTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography
import com.celta.launcher.ui.main.AppScreenTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Immutable
data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap
)

/**
 * Diálogo de gaveta de aplicativos do Celta Launcher refatorado em Atomic Design.
 * Baseado no template automotivo acessível com alvos de toque >= 56dp e suporte a TV/D-pad.
 */
@Composable
fun AppDrawerDialog(
    onDismiss: () -> Unit,
    onSelectTab: (AppScreenTab) -> Unit,
    onOpenTrip: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onToggleMode: () -> Unit,
    demo: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pm = context.packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .distinctBy { it.activityInfo.packageName }
                    .filter { it.activityInfo.packageName != context.packageName }
                    .mapNotNull { info ->
                        runCatching {
                            InstalledAppItem(
                                packageName = info.activityInfo.packageName,
                                label = info.loadLabel(pm).toString(),
                                icon = info.loadIcon(pm).toBitmap(64, 64).asImageBitmap()
                            )
                        }.getOrNull()
                    }
                    .sortedBy { it.label.lowercase(Locale.getDefault()) }
            }
        }
        apps = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }

    AutomotiveModalDialogTemplate(
        title = "APLICATIVOS & SISTEMA",
        subtitle = "Atalhos rápidos do veículo e aplicativos instalados",
        icon = Icons.Rounded.Apps,
        iconTint = AutomotiveColors.Mint,
        onDismiss = onDismiss,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
        ) {
            // Seção de Atalhos Rápidos do Celta
            Text(
                text = "ATALHOS DA CENTRAL CELTA",
                style = AutomotiveTypography.TitleSmall,
                color = AutomotiveColors.Mint
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
            ) {
                QuickAppLauncherCard(
                    title = "Início",
                    icon = Icons.Rounded.Home,
                    accentColor = AutomotiveColors.Mint,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onSelectTab(AppScreenTab.CLUSTER)
                    }
                )
                QuickAppLauncherCard(
                    title = "Veículo",
                    icon = Icons.Rounded.DirectionsCar,
                    accentColor = AutomotiveColors.Mint,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onSelectTab(AppScreenTab.GARAGE_3D)
                    }
                )
                QuickAppLauncherCard(
                    title = "Diagnóstico",
                    icon = Icons.Rounded.Build,
                    accentColor = AutomotiveColors.Amber,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onSelectTab(AppScreenTab.DIAGNOSTICS)
                    }
                )
                QuickAppLauncherCard(
                    title = "Viagem",
                    icon = Icons.Rounded.Route,
                    accentColor = AutomotiveColors.Blue,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenTrip()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
            ) {
                QuickAppLauncherCard(
                    title = "Manutenção",
                    icon = Icons.Rounded.Handyman,
                    accentColor = AutomotiveColors.Purple,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenMaintenance()
                    }
                )
                QuickAppLauncherCard(
                    title = if (demo) "Usar USB Real" else "Demonstração",
                    icon = Icons.Rounded.Usb,
                    accentColor = if (demo) AutomotiveColors.Amber else AutomotiveColors.Mint,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleMode
                )
            }

            Spacer(modifier = Modifier.height(AutomotiveSpacing.xs))

            // Seção de Apps Instalados
            Text(
                text = "APLICATIVOS INSTALADOS (${apps.size})",
                style = AutomotiveTypography.TitleSmall,
                color = AutomotiveColors.TextSecondary
            )

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Carregando aplicativos do sistema...",
                        style = AutomotiveTypography.BodyMedium,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            } else if (failed || apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (failed) "Não foi possível carregar os aplicativos." else "Nenhum outro aplicativo encontrado.",
                        style = AutomotiveTypography.BodyMedium,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 120.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        InstalledAppCard(
                            app = app,
                            onClick = {
                                openApplication(context, app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAppLauncherCard(
    title: String,
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = AutomotiveSpacing.minTouchTarget)
            .clip(RoundedCornerShape(12.dp))
            .background(AutomotiveColors.SurfaceVariant)
            .border(1.dp, AutomotiveColors.BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = AutomotiveSpacing.xs, vertical = AutomotiveSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AutomotiveIcon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                size = AutomotiveIconSize.STANDARD
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = AutomotiveTypography.BodyExtraSmall.copy(fontWeight = FontWeight.Bold),
                color = AutomotiveColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstalledAppCard(
    app: InstalledAppItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 88.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(AutomotiveColors.SurfaceVariant)
            .border(1.dp, AutomotiveColors.BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(AutomotiveSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = AutomotiveTypography.BodyExtraSmall.copy(fontWeight = FontWeight.Medium),
                color = AutomotiveColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun openApplication(context: Context, packageName: String) {
    runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return@runCatching false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.onFailure {
        Toast.makeText(context, "Não foi possível abrir o aplicativo", Toast.LENGTH_SHORT).show()
    }
}
