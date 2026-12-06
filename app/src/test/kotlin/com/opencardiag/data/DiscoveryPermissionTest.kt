package com.opencardiag.data

import android.Manifest
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Regression: connecting over Bluetooth crashed on Android 12+ because cancelDiscovery() needs BLUETOOTH_SCAN. */
class DiscoveryPermissionTest {
    @Test
    fun `cancelDiscovery is guarded by the permission each Android version requires`() {
        val cases =
            listOf(
                26 to Manifest.permission.BLUETOOTH_ADMIN,
                30 to Manifest.permission.BLUETOOTH_ADMIN,
                31 to Manifest.permission.BLUETOOTH_SCAN,
                37 to Manifest.permission.BLUETOOTH_SCAN,
            )
        cases.forEach { (sdk, permission) ->
            assertWithMessage("API $sdk").that(discoveryCancelPermission(sdk)).isEqualTo(permission)
        }
    }
}
