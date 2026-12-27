package com.lifetracker.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.*
import androidx.health.connect.client.time.TimeRangeFilter
import com.lifetracker.app.engine.*
import java.time.*

/** Reads steps, sleep, food and water from Health Connect, the place where Android keeps health data on the phone. */
object Phone {
    val WANT = setOf(HealthPermission.getReadPermission(StepsRecord::class), HealthPermission.getReadPermission(SleepSessionRecord::class))
    val FOOD = setOf(HealthPermission.getReadPermission(NutritionRecord::class), HealthPermission.getReadPermission(HydrationRecord::class))
    enum class State { READY, INSTALL, NONE }
    fun state(c: Context) = when (HealthConnectClient.getSdkStatus(c)) { HealthConnectClient.SDK_AVAILABLE -> State.READY; HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> State.INSTALL; else -> State.NONE }
    fun installIntent() = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata"))
    fun manageIntent() = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
    suspend fun granted(c: Context): Set<String> = if (state(c) != State.READY) emptySet() else HealthConnectClient.getOrCreate(c).permissionController.getGrantedPermissions() intersect (WANT + FOOD)

    suspend fun read(c: Context, from: Int, to: Int, body: Boolean, food: Boolean): Map<Int, PhoneDay> { val ok = granted(c) intersect ((if (body) WANT else emptySet()) + (if (food) FOOD else emptySet())); check(ok.isNotEmpty()) { "not connected" }; val h = HealthConnectClient.getOrCreate(c); val out = HashMap<Int, PhoneDay>()
        val a = from.date().atStartOfDay(); val b = to.date().plusDays(1).atStartOfDay()
        if (HealthPermission.getReadPermission(StepsRecord::class) in ok) h.aggregateGroupByPeriod(AggregateGroupByPeriodRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(a, b), java.time.Period.ofDays(1))).forEach { r -> r.result[StepsRecord.COUNT_TOTAL]?.let { n -> val d = r.startTime.toLocalDate().ep(); out[d] = (out[d] ?: PhoneDay()).copy(steps = n.toDouble()) } }
        // Health Connect only adds up apps on its own priority list. For a day it leaves empty, take the busiest single app, so nothing is counted twice.
        if (HealthPermission.getReadPermission(StepsRecord::class) in ok && (from..to).any { out[it]?.steps == null }) { val by = HashMap<Pair<Int, String>, Double>(); var page: String? = null
            do { val r = h.readRecords(ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { val d = it.startTime.atZone(it.startZoneOffset ?: ZoneId.systemDefault()).toLocalDate().ep(); by.merge(d to it.metadata.dataOrigin.packageName, it.count.toDouble()) { x, y -> x + y } }; page = r.pageToken } while (page != null)
            by.entries.groupBy({ it.key.first }, { it.value }).forEach { (d, l) -> if (d in from..to && out[d]?.steps == null) out[d] = (out[d] ?: PhoneDay()).copy(steps = l.max()) } }
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in ok) { val s = ArrayList<Pair<Long, Long>>(); var page: String? = null
            fun m(i: Instant, z: ZoneOffset?) = i.atZone(z ?: ZoneId.systemDefault()).toLocalDateTime().let { it.toLocalDate().toEpochDay() * 1440 + it.hour * 60 + it.minute }
            do { val r = h.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(a.minusHours(14), b), pageToken = page)); r.records.forEach { s += m(it.startTime, it.startZoneOffset) to m(it.endTime, it.endZoneOffset) }; page = r.pageToken } while (page != null)
            nights(s).forEach { (d, n) -> if (d in from..to) out[d] = (out[d] ?: PhoneDay()).copy(bed = n.first, wake = n.second) } }
        val zone = ZoneId.systemDefault()
        if (HealthPermission.getReadPermission(NutritionRecord::class) in ok) { val m = HashMap<Pair<Int, String>, DoubleArray>(); var page: String? = null
            do { val r = h.readRecords(ReadRecordsRequest(NutritionRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { x -> val v = m.getOrPut(x.startTime.atZone(x.startZoneOffset ?: zone).toLocalDate().ep() to x.metadata.dataOrigin.packageName) { DoubleArray(4) { NA } }
                listOf(x.energy?.inKilocalories, x.protein?.inGrams, x.totalCarbohydrate?.inGrams, x.totalFat?.inGrams).forEachIndexed { i, q -> if (q != null) v[i] = (v[i].orNull() ?: 0.0) + q } }; page = r.pageToken } while (page != null)
            m.entries.groupBy { it.key.first }.forEach { (d, l) -> if (d in from..to) { val app = foodSource(l.associate { it.key.second to (it.value[0].orNull() ?: 0.0) }); val v = l.first { it.key.second == app }.value.map { if (it.ok) Math.round(it).toDouble() else null }; out[d] = (out[d] ?: PhoneDay()).copy(kcal = v[0], protein = v[1], carbs = v[2], fats = v[3]) } } }
        if (HealthPermission.getReadPermission(HydrationRecord::class) in ok) { val m = HashMap<Pair<Int, String>, Double>(); var page: String? = null
            do { val r = h.readRecords(ReadRecordsRequest(HydrationRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { x -> m.merge(x.startTime.atZone(x.startZoneOffset ?: zone).toLocalDate().ep() to x.metadata.dataOrigin.packageName, x.volume.inMilliliters) { p, q -> p + q } }; page = r.pageToken } while (page != null)
            m.entries.groupBy { it.key.first }.forEach { (d, l) -> if (d in from..to) out[d] = (out[d] ?: PhoneDay()).copy(water = Math.round(l.maxOf { it.value }).toDouble()) } }
        return out }
}
