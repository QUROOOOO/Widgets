package com.archak.tessera.core.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.archak.tessera.core.model.BatterySnapshot
import com.archak.tessera.core.model.BleBatteryDevice
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs

class BatteryAndBleRepository(private val context: Context) {

  companion object {
    private val BATTERY_SERVICE_UUID = UUID.fromString("0000180F-0000-1000-8000-00805f9b34fb")
    private val BATTERY_CHAR_UUID = UUID.fromString("00002A19-0000-1000-8000-00805f9b34fb")
    private val cachedBleDevices = mutableMapOf<String, BleBatteryDevice>()
  }

  fun readPhoneBattery(): BatterySnapshot {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    val level = sticky?.let {
      val raw = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
      val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
      if (raw >= 0) (raw * 100) / scale else null
    } ?: bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 80

    val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
      status == BatteryManager.BATTERY_STATUS_FULL ||
      (bm?.isCharging == true)

    val tempTenths = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
    val voltageMv = sticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4000) ?: 4000
    val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
    val watts = abs((currentUa / 1_000_000.0) * (voltageMv / 1000.0))

    val ttfMs = if (isCharging) bm?.computeChargeTimeRemaining() ?: -1L else -1L
    val ttfMin = if (ttfMs > 0L) (ttfMs / 60_000L).toInt() else null

    return BatterySnapshot(
      phonePercent = level,
      isCharging = isCharging,
      chargeWatts = watts,
      temperatureC = tempTenths / 10.0,
      timeToFullMinutes = ttfMin,
      bleDevices = cachedBleDevices.values.toList(),
    )
  }

  fun hasBluetoothPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
      PackageManager.PERMISSION_GRANTED

  @SuppressLint("MissingPermission")
  suspend fun refreshConnectedBleBatteries(): List<BleBatteryDevice> {
    if (!hasBluetoothPermission()) return emptyList()
    val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
    val adapter: BluetoothAdapter = btManager.adapter ?: return emptyList()
    if (!adapter.isEnabled) return emptyList()

    val gattConnected = btManager.getConnectedDevices(BluetoothProfile.GATT)
    for (device in gattConnected.take(3)) {
      val pct = withTimeoutOrNull(2500L) { readBleBatteryOnce(device) }
      if (pct != null && pct in 0..100) {
        val label = device.name?.takeIf { it.isNotBlank() } ?: "BLE Device"
        cachedBleDevices[device.address] = BleBatteryDevice(device.address, label, pct)
      }
    }
    return cachedBleDevices.values.toList()
  }

  @SuppressLint("MissingPermission")
  private suspend fun readBleBatteryOnce(device: android.bluetooth.BluetoothDevice): Int? =
    suspendCancellableCoroutine { cont ->
      var gattRef: BluetoothGatt? = null
      val cb = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
          if (newState == BluetoothProfile.STATE_CONNECTED) {
            gatt.discoverServices()
          } else if (newState == BluetoothProfile.STATE_DISCONNECTED && cont.isActive) {
            gatt.close()
            cont.resume(null)
          }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
          val char = gatt.getService(BATTERY_SERVICE_UUID)?.getCharacteristic(BATTERY_CHAR_UUID)
          if (status == BluetoothGatt.GATT_SUCCESS && char != null) {
            @Suppress("DEPRECATION")
            gatt.readCharacteristic(char)
          } else if (cont.isActive) {
            gatt.close()
            cont.resume(null)
          }
        }

        @Deprecated("Deprecated in API 33; kept for API 31-32 compatibility")
        override fun onCharacteristicRead(
          gatt: BluetoothGatt,
          characteristic: BluetoothGattCharacteristic,
          status: Int,
        ) {
          val pct = if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BATTERY_CHAR_UUID) {
            characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
          } else null
          gatt.close()
          if (cont.isActive) cont.resume(pct)
        }
      }
      gattRef = device.connectGatt(context, false, cb)
      cont.invokeOnCancellation { gattRef?.close() }
    }
}
