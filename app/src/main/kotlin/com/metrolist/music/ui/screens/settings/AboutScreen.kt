/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.utils.backToMain

private data class InfoLink(val title: String, val desc: String, val icon: Int, val url: String)

private val infoLinks = listOf(
    InfoLink("Developer", "AIZULRAMDN27", R.drawable.github, "https://github.com/aizul27"),
    InfoLink("Kode sumber Meloflow", "github.com/aizul27/Muzz", R.drawable.github, "https://github.com/aizul27/Muzz/tree/Muzz"),
    InfoLink("Berbasis Metrolist", "Karya Mo Agamy dan para kontributor", R.drawable.info, "https://github.com/MetrolistGroup/Metrolist"),
    InfoLink("Lisensi GPL-3.0", "Tanpa jaminan apa pun", R.drawable.info, "https://github.com/aizul27/Muzz/blob/Muzz/LICENSE"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
) {
    val uriHandler = LocalUriHandler.current
    val windowInsets = LocalPlayerAwareWindowInsets.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(16.dp))

        ElevatedCard(shape = RoundedCornerShape(32.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                Text("Meloflow", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                Text("oleh AIZULRAMDN27", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Versi dasar ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(24.dp))

        Material3SettingsGroup(
            title = "Informasi",
            items = infoLinks.map { link ->
                Material3SettingsItem(
                    icon = painterResource(link.icon),
                    title = { Text(link.title, fontWeight = FontWeight.SemiBold) },
                    description = { Text(link.desc) },
                    onClick = { uriHandler.openUri(link.url) },
                )
            },
        )

        Spacer(Modifier.height(24.dp))

        // Log diagnostik sementara untuk mencari penyebab lagu mati sendiri
        val context = LocalContext.current
        val logPrefs = remember { context.getSharedPreferences("muzz_log", Context.MODE_PRIVATE) }
        var logText by remember { mutableStateOf(logPrefs.getString("log", "") ?: "") }
        ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Log diagnostik (sementara)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (logText.isBlank()) "Belum ada catatan." else logText,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row {
                    TextButton(onClick = { logText = logPrefs.getString("log", "") ?: "" }) { Text("Segarkan") }
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Meloflow log", logText))
                    }) { Text("Salin") }
                    TextButton(onClick = {
                        logPrefs.edit().clear().apply()
                        logText = ""
                    }) { Text("Hapus") }
                }
            }
        }

        Spacer(Modifier.height(48.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.about)) },
        navigationIcon = {
            IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.cd_back))
            }
        },
    )
}
