package com.marka87.mhealth.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import com.marka87.mhealth.domain.Access
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

const val PROVIDER = "com.google.android.apps.healthdata"
val readSteps = setOf(HealthPermission.getReadPermission(StepsRecord::class))

class HealthConnect @Inject constructor(@ApplicationContext private val context: Context) {
    suspend fun check(): Access = withContext(Dispatchers.IO) {
        try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> {
                    val granted = HealthConnectClient.getOrCreate(context)
                        .permissionController.getGrantedPermissions()
                    if (granted.containsAll(readSteps)) Access.GRANTED else Access.NO_ACCESS
                }
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Access.INSTALL_OR_UPDATE
                else -> Access.UNSUPPORTED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            Access.NO_ACCESS
        } catch (_: Exception) {
            Access.ERROR
        }
    }
}
