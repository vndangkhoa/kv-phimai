package com.phimai.android.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phimai.android.BuildConfig
import com.phimai.android.data.model.QualityTier
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleGroupedSection
import com.phimai.android.ui.components.AppleInsetDivider
import com.phimai.android.ui.components.ApplePillChip
import com.phimai.android.ui.components.MaxReadableWidthDp
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val palette = cinema
    val serverUrl by viewModel.serverUrl.collectAsState()
    val defaultQuality by viewModel.defaultQuality.collectAsState()
    val autoPlayNext by viewModel.autoPlayNext.collectAsState()
    val stackSeries by viewModel.stackSeries.collectAsState()
    val healthState by viewModel.healthState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    val chromeInsets = LocalChromeInsets.current
    val windowState = LocalWindowState.current

    var draftUrl by remember(serverUrl) { mutableStateOf(serverUrl) }
    var desktopPane by rememberSaveable { mutableIntStateOf(0) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.checkHealth()
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.slate,
            title = { Text("Xóa lịch sử xem?", color = palette.ivory, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Toàn bộ lịch sử xem và vị trí phát gần nhất trên thiết bị sẽ bị xóa.",
                    color = palette.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    showClearConfirm = false
                }) {
                    Text("Xóa lịch sử", color = palette.crimsonSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Hủy", color = palette.gold, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    val serverSection: @Composable () -> Unit = {
        AppleGroupedSection(
            header = "Máy chủ PhimAI",
            footer = "Mặc định phimai.khoavo.vndns.net. Bạn có thể trỏ sang máy chủ tự host LAN hoặc Synology NAS."
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = draftUrl,
                    onValueChange = { draftUrl = it },
                    singleLine = true,
                    shape = RoundedCornerShape(CinemaRadius.element),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.gold,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.ivory,
                        unfocusedTextColor = palette.ivory,
                        focusedContainerColor = palette.slateRaised,
                        unfocusedContainerColor = palette.slateRaised
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.saveServerUrl(draftUrl) },
                        shape = RoundedCornerShape(CinemaRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.gold,
                            contentColor = palette.accentOnGold
                        ),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Lưu & Kiểm tra", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            draftUrl = PhimAiUtils.DEFAULT_SERVER_URL
                            viewModel.saveServerUrl(PhimAiUtils.DEFAULT_SERVER_URL)
                        },
                        shape = RoundedCornerShape(CinemaRadius.pill),
                        border = BorderStroke(0.75.dp, palette.borderEmphasized),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Mặc định", color = palette.textSecondary, fontSize = 14.sp)
                    }
                }
            }
            AppleInsetDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val statusColor = when {
                    healthState.checking -> palette.textMuted
                    healthState.error != null -> palette.crimsonSoft
                    healthState.health?.ok == true -> palette.emerald
                    else -> palette.amber
                }
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                val statusText = when {
                    healthState.checking -> "Đang kiểm tra máy chủ..."
                    healthState.error != null -> "Lỗi: ${healthState.error}"
                    healthState.health != null -> {
                        val h = healthState.health!!
                        "Kết nối OK • v${h.version} • ${h.liveFilms} phim khả dụng • Video Backend: ${if (h.backendConfigured) "Sẵn sàng" else "Chưa cấu hình"}"
                    }
                    else -> "Chưa kiểm tra"
                }
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    val playbackSection: @Composable () -> Unit = {
        AppleGroupedSection(
            header = "Phát video & Giao diện lưới"
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chất lượng phát mặc định",
                    color = palette.ivory,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualityTier.entries.forEach { tier ->
                        ApplePillChip(
                            label = tier.label,
                            selected = defaultQuality == tier,
                            onClick = { viewModel.setDefaultQuality(tier) }
                        )
                    }
                }
            }
            AppleInsetDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Tự động chuyển tập tiếp theo",
                        color = palette.ivory,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Phát nối tiếp khi hết phim hoặc hết tập",
                        color = palette.textMuted,
                        fontSize = 12.5.sp
                    )
                }
                Switch(
                    checked = autoPlayNext,
                    onCheckedChange = { viewModel.setAutoPlayNext(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.accentOnGold,
                        checkedTrackColor = palette.gold
                    )
                )
            }
            AppleInsetDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Gom bộ phim theo tập trên lưới",
                        color = palette.ivory,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Hiển thị thẻ chồng tập kèm nút chọn tập nhanh",
                        color = palette.textMuted,
                        fontSize = 12.5.sp
                    )
                }
                Switch(
                    checked = stackSeries,
                    onCheckedChange = { viewModel.setStackSeries(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.accentOnGold,
                        checkedTrackColor = palette.gold
                    )
                )
            }
        }
    }

    val appDataSection: @Composable () -> Unit = {
        AppleGroupedSection(
            header = "Ứng dụng & Dữ liệu",
            footer = "Giao diện tự động thích ứng Sáng / Tối theo cài đặt hệ thống thiết bị."
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Phiên bản", color = palette.ivory, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("PhimAI Android v${BuildConfig.VERSION_NAME}", color = palette.textSecondary, fontSize = 14.sp)
            }
            AppleInsetDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.checkUpdate() },
                        shape = RoundedCornerShape(CinemaRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.slateRaised,
                            contentColor = palette.ivory
                        ),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text(if (updateState.checking) "Đang kiểm tra..." else "Kiểm tra cập nhật", fontSize = 14.sp)
                    }
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(CinemaRadius.pill),
                        border = BorderStroke(0.75.dp, palette.crimsonSoft.copy(alpha = 0.5f)),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Xóa lịch sử xem", color = palette.crimsonSoft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                updateState.statusMessage?.let { msg ->
                    Text(msg, color = palette.textSecondary, fontSize = 13.sp)
                }
                if (updateState.downloading) {
                    LinearProgressIndicator(
                        progress = { updateState.progress },
                        color = palette.gold,
                        trackColor = palette.slateRaised,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                updateState.update?.let { info ->
                    Button(
                        onClick = { viewModel.downloadAndInstallUpdate(info.downloadUrl) },
                        shape = RoundedCornerShape(CinemaRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.gold,
                            contentColor = palette.accentOnGold
                        ),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Tải & Cài v${info.latestVersion}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (windowState.isDesktop) {
        // Apple macOS style 2-pane Settings window
        val panes = listOf(
            Triple(0, "Máy chủ PhimAI", Icons.Outlined.Dns),
            Triple(1, "Phát video & Lưới", Icons.Outlined.PlayCircle),
            Triple(2, "Ứng dụng & Dữ liệu", Icons.Outlined.Info)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.backgroundGrouped)
                .padding(top = chromeInsets.topPadding)
        ) {
            Column(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight()
                    .background(palette.slate)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Cài đặt",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ivory,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                )
                panes.forEach { (idx, title, icon) ->
                    val selected = desktopPane == idx
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clip(shape)
                            .background(if (selected) palette.goldMuted else Color.Transparent)
                            .appleHoverHighlight(shape)
                            .clickable { desktopPane = idx }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) palette.gold else palette.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = title,
                            color = if (selected) palette.gold else palette.ivory,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
            VerticalDivider(thickness = 0.5.dp, color = palette.border)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = 22.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.widthIn(max = MaxReadableWidthDp.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (desktopPane) {
                        0 -> serverSection()
                        1 -> playbackSection()
                        else -> appDataSection()
                    }
                    Spacer(Modifier.height(chromeInsets.bottomPadding))
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.backgroundGrouped),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxReadableWidthDp.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = chromeInsets.topPadding + 8.dp,
                        bottom = chromeInsets.bottomPadding + 20.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "Cài đặt",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ivory
                )
                serverSection()
                playbackSection()
                appDataSection()
            }
        }
    }
}
