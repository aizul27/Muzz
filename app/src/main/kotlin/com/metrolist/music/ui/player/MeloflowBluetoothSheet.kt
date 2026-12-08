/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.metrolist.music.eq.data.EQProfileRepository
import com.metrolist.music.eq.data.MeloflowEqPresets
import com.metrolist.music.ui.component.muzzGlassSurface
import com.metrolist.music.utils.rememberPreference
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MeloflowEqEntryPoint {
    fun eqRepo(): EQProfileRepository
}

private val ClearLevelKey = intPreferencesKey("meloflowBtClearLevel")
private val ClearPrevKey = stringPreferencesKey("meloflowBtClearPrev")
private const val CLEAR_ID = "meloflow_bt_clear"

private fun btPerms(): Array<String> =
    if (Build.VERSION.SDK_INT >= 31) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

private fun hasBtPerms(context: Context): Boolean =
    btPerms().all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private fun isAudioDevice(d: BluetoothDevice): Boolean =
    d.bluetoothClass?.let {
        it.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO || it.hasService(BluetoothClass.Service.AUDIO)
    } ?: false

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .muzzGlassSurface(RoundedCornerShape(24.dp), MaterialTheme.colorScheme.onSurface, tintAlpha = 0.10f, elevation = 0.dp)
                .padding(16.dp),
    ) {
        Column { content() }
    }
}

/** Bluetooth Meloflow: cari perangkat sekitar, pasangkan/sambungkan, dan penjernih audio. */
@Composable
internal fun MeloflowBluetoothSheet() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adapter: BluetoothAdapter? = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter }
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var permsOk by remember { mutableStateOf(hasBtPerms(context)) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            permsOk = hasBtPerms(context)
        }

    var btOn by remember { mutableStateOf(adapter?.isEnabled == true) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val devices = remember { mutableStateMapOf<String, BluetoothDevice>() }
    var connected by remember { mutableStateOf(setOf<String>()) }
    var a2dp by remember { mutableStateOf<BluetoothProfile?>(null) }

    fun addDevice(d: BluetoothDevice) {
        runCatching {
            if (d.name.isNullOrBlank()) return
            if (isAudioDevice(d) || (d.bondState == BluetoothDevice.BOND_BONDED && d.bluetoothClass == null)) {
                devices[d.address] = d
            }
        }
    }

    fun startScan() {
        if (adapter == null || !permsOk || !adapter.isEnabled) return
        runCatching {
            adapter.cancelDiscovery()
            adapter.bondedDevices?.forEach { addDevice(it) }
            scanning = adapter.startDiscovery()
        }.onFailure { message = "Gagal mulai mencari perangkat" }
    }

    DisposableEffect(permsOk, btOn) {
        if (adapter == null || !permsOk || !btOn) return@DisposableEffect onDispose {}
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    when (i.action) {
                        BluetoothDevice.ACTION_FOUND -> {
                            val d: BluetoothDevice? =
                                if (Build.VERSION.SDK_INT >= 33) {
                                    i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                                } else {
                                    @Suppress("DEPRECATION")
                                    i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                                }
                            d?.let { addDevice(it) }
                        }
                        BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> scanning = false
                        BluetoothDevice.ACTION_BOND_STATE_CHANGED -> tick++
                    }
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        runCatching {
            adapter.getProfileProxy(
                context,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        if (profile == BluetoothProfile.A2DP) a2dp = proxy
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        if (profile == BluetoothProfile.A2DP) a2dp = null
                    }
                },
                BluetoothProfile.A2DP,
            )
        }
        startScan()
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { adapter.cancelDiscovery() }
            a2dp?.let { p -> runCatching { adapter.closeProfileProxy(BluetoothProfile.A2DP, p) } }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            btOn = adapter?.isEnabled == true
            connected =
                runCatching {
                    audio
                        .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                        .filter {
                            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                                (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                        }.map { it.address }
                        .toSet()
                }.getOrDefault(emptySet())
            delay(1500)
        }
    }

    // ---- penjernih audio ----
    val repo = remember { EntryPointAccessors.fromApplication(context.applicationContext, MeloflowEqEntryPoint::class.java).eqRepo() }
    val active by repo.activeProfile.collectAsState()
    val clearOn = active?.id == CLEAR_ID
    var level by rememberPreference(ClearLevelKey, 1)
    var prevId by rememberPreference(ClearPrevKey, "")

    fun applyClear(lv: Int) {
        val base = MeloflowEqPresets.all.first { it.id == "meloflow_template_jernih" }
        val k = listOf(0.6, 1.0, 1.4)[lv.coerceIn(0, 2)]
        val profile =
            base.copy(
                id = CLEAR_ID,
                name = "Penjernih Bluetooth",
                deviceModel = "Penjernih Bluetooth",
                bands = base.bands.map { it.copy(gain = it.gain * k) },
                preamp = base.preamp - (k - 1.0) * 2.0,
            )
        scope.launch {
            repo.saveProfile(profile)
            repo.setActiveProfile(CLEAR_ID)
        }
    }

    val btNames = devices.values.filter { it.address in connected }.joinToString { runCatching { it.name }.getOrDefault("") }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Bluetooth", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // ---- perangkat sekitar ----
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Perangkat sekitar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            adapter == null -> "HP ini tidak punya Bluetooth."
                            !btOn -> "Bluetooth sedang mati."
                            !permsOk -> "Perlu izin untuk mencari perangkat."
                            scanning -> "Mencari perangkat..."
                            connected.isNotEmpty() -> "Tersambung" + (if (btNames.isNotBlank()) ": $btNames" else "")
                            else -> "Ketuk Cari ulang untuk memindai."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when {
                    adapter == null -> {}
                    !btOn ->
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("Nyalakan") }
                    !permsOk -> TextButton(onClick = { launcher.launch(btPerms()) }) { Text("Izinkan") }
                    else -> TextButton(onClick = { startScan() }) { Text(if (scanning) "..." else "Cari ulang") }
                }
            }
            if (permsOk && btOn) {
                val list =
                    remember(devices.toMap(), connected, tick) {
                        devices.values.sortedWith(
                            compareByDescending<BluetoothDevice> { it.address in connected }
                                .thenByDescending { it.bondState == BluetoothDevice.BOND_BONDED }
                                .thenBy { runCatching { it.name }.getOrDefault("") },
                        )
                    }
                if (list.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Belum ada perangkat audio. Nyalakan mode pairing di headset atau speaker, lalu Cari ulang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                list.forEach { d ->
                    val isConnected = d.address in connected
                    val bonded = d.bondState == BluetoothDevice.BOND_BONDED
                    val bonding = d.bondState == BluetoothDevice.BOND_BONDING
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isConnected && !bonding) {
                                    runCatching { adapter?.cancelDiscovery() }
                                    if (!bonded) {
                                        val ok = runCatching { d.createBond() }.getOrDefault(false)
                                        message = if (ok) "Memasangkan... setujui permintaan pairing kalau muncul." else "Gagal memasangkan perangkat ini."
                                    } else {
                                        val ok =
                                            runCatching {
                                                val p = a2dp ?: error("no proxy")
                                                p.javaClass.getMethod("connect", BluetoothDevice::class.java).invoke(p, d) as? Boolean ?: false
                                            }.getOrDefault(false)
                                        if (ok) {
                                            message = "Menyambungkan ke ${runCatching { d.name }.getOrDefault("")}..."
                                        } else {
                                            message = "HP ini tidak mengizinkan sambung otomatis. Pilih perangkatnya di Pengaturan Bluetooth."
                                            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                        }
                                    }
                                }.padding(vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(runCatching { d.name }.getOrDefault("Perangkat"), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                when {
                                    isConnected -> "Tersambung"
                                    bonding -> "Memasangkan..."
                                    bonded -> "Tersimpan, ketuk untuk menyambungkan"
                                    else -> "Baru, ketuk untuk memasangkan"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isConnected) Text("\u2713", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            message?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }) { Text("Buka Pengaturan Bluetooth") }
        }

        // ---- penjernih audio ----
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Penjernih audio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Menjernihkan vokal dan treble, mengurangi suara berdengung dan keruh di headset atau speaker Bluetooth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = clearOn,
                    onCheckedChange = { on ->
                        if (on) {
                            val cur = active?.id
                            prevId = if (cur != null && cur != CLEAR_ID) cur else prevId
                            applyClear(level)
                        } else {
                            scope.launch { repo.setActiveProfile(prevId.ifBlank { null }) }
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Ringan", "Sedang", "Kuat").forEachIndexed { i, label ->
                    TextButton(onClick = {
                        level = i
                        if (clearOn) applyClear(i)
                    }) {
                        Text(label, fontWeight = if (level == i) FontWeight.Bold else FontWeight.Normal, color = if (level == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(
                "Memakai equalizer bawaan Meloflow, jadi mematikan ini mengembalikan profil equalizer sebelumnya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
