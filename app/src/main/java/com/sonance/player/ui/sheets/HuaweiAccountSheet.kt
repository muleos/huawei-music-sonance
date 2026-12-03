package com.sonance.player.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonance.player.SonanceViewModel
import com.sonance.player.ui.theme.LocalSkin
import com.sonance.player.ui.theme.solidSurface

/**
 * 华为音乐账号面板：只展示昵称与退出入口。
 *
 * 不用头像 —— 华为音乐 session 只保证昵称，头像接口在部分账号上是空的，
 * 与其画一个空圈，不如像系统账号页那样只写昵称。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuaweiAccountSheet(
    vm: SonanceViewModel,
    onDismiss: () -> Unit
) {
    val skin = LocalSkin.current
    val account = vm.huaweiAccount ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = skin.surface.solidSurface()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(skin.surface3),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.nickname.take(1).ifBlank { "华" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = skin.accent
                    )
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        text = account.nickname.ifBlank { "华为音乐账号" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = skin.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "华为音乐 · 已登录",
                        style = MaterialTheme.typography.labelSmall,
                        color = skin.textDim
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            SheetAction(
                label = "刷新我的歌单",
                onClick = {
                    vm.loadOnlineHome(force = true)
                    onDismiss()
                }
            )
            Spacer(Modifier.height(8.dp))
            SheetAction(
                label = "退出华为音乐账号",
                danger = true,
                onClick = {
                    vm.logoutHuawei()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun SheetAction(label: String, danger: Boolean = false, onClick: () -> Unit) {
    val skin = LocalSkin.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(skin.surface2)
            .border(0.8.dp, if (danger) skin.accent.copy(alpha = 0.35f) else skin.accentDim, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) skin.accent else skin.text
        )
    }
}
