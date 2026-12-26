package com.fitviet.app.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant

/** Whether Health Connect can be used on this device right now. */
enum class HealthConnectAvailability {
    /** Android 8 (or a device without HC support): nothing to offer. */
    NOT_SUPPORTED,

    /** Android 9-13 without the Health Connect app: offer the Play Store listing. */
    NOT_INSTALLED,

    /** Installed but too old for this client library: offer the Play Store listing to update. */
    UPDATE_REQUIRED,
    AVAILABLE,
}

/** The permissions FitViet asks for. Reading weight is optional for the user (they can deny it and
 * keep writing); the switch only needs the two write permissions. */
object HealthPermissions {
    val WRITE_EXERCISE: String = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    val WRITE_WEIGHT: String = HealthPermission.getWritePermission(WeightRecord::class)
    val READ_WEIGHT: String = HealthPermission.getReadPermission(WeightRecord::class)

    val REQUESTED: Set<String> = setOf(WRITE_EXERCISE, WRITE_WEIGHT, READ_WEIGHT)
    val REQUIRED_FOR_SYNC: Set<String> = setOf(WRITE_EXERCISE, WRITE_WEIGHT)
}

/**
 * The thin edge between FitViet and the Health Connect client, behind an interface so [HealthConnectSync]
 * is tested with a fake (no device, no Health Connect app needed). Every method that talks to Health
 * Connect may throw (service unavailable, permission revoked mid-call, rate limit): callers catch.
 */
interface HealthConnectGateway {
    fun availability(): HealthConnectAvailability

    suspend fun grantedPermissions(): Set<String>

    suspend fun insert(records: List<Record>)

    suspend fun deleteWeights(clientRecordIds: List<String>)

    suspend fun readWeights(since: Instant, until: Instant): List<WeightRecord>
}

class AndroidHealthConnectGateway(context: Context) : HealthConnectGateway {
    private val appContext = context.applicationContext

    override fun availability(): HealthConnectAvailability {
        // HC needs Android 9+. getSdkStatus already says "unavailable" below that, but checking first
        // avoids binding attempts on old devices.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return HealthConnectAvailability.NOT_SUPPORTED
        return when (HealthConnectClient.getSdkStatus(appContext, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            // On Android 9-13 the library reports a missing app as "update required" too: tell the
            // two apart, so the screen can say "install" rather than "update".
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                if (isProviderInstalled()) HealthConnectAvailability.UPDATE_REQUIRED else HealthConnectAvailability.NOT_INSTALLED
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Android 14+ has Health Connect built in; "unavailable" there means it is disabled
                // or restricted (e.g. a work profile), not something the Play Store can fix.
                HealthConnectAvailability.NOT_SUPPORTED
            } else {
                HealthConnectAvailability.NOT_INSTALLED
            }
        }
    }

    private fun isProviderInstalled(): Boolean = try {
        appContext.packageManager.getPackageInfo(PROVIDER_PACKAGE, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    private fun client(): HealthConnectClient = HealthConnectClient.getOrCreate(appContext, PROVIDER_PACKAGE)

    override suspend fun grantedPermissions(): Set<String> = client().permissionController.getGrantedPermissions()

    override suspend fun insert(records: List<Record>) {
        if (records.isEmpty()) return
        records.chunked(MAX_BATCH).forEach { client().insertRecords(it) }
    }

    override suspend fun deleteWeights(clientRecordIds: List<String>) {
        if (clientRecordIds.isEmpty()) return
        client().deleteRecords(WeightRecord::class, recordIdsList = emptyList(), clientRecordIdsList = clientRecordIds)
    }

    override suspend fun readWeights(since: Instant, until: Instant): List<WeightRecord> =
        client().readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(since, until))).records

    companion object {
        /** Health Connect's provider on Android 9-13 (Play Store app); also the Android 14+ module. */
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

        /** Health Connect caps a single insert request; stay well under it. */
        private const val MAX_BATCH = 100

        /** Opens Health Connect's Play Store listing (install or update), via the onboarding deep
         * link Google documents for this. */
        fun playStoreIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
            putExtra("overlay", true)
            putExtra("callerId", "com.fitviet.app")
        }

        /** Browser fallback when the Play Store app is missing. */
        fun playStoreWebIntent(): Intent =
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE"))

        /** Health Connect's own settings, where the user manages FitViet's permissions and data. */
        fun manageIntent(context: Context): Intent =
            HealthConnectClient.getHealthConnectManageDataIntent(context.applicationContext, PROVIDER_PACKAGE)
    }
}
