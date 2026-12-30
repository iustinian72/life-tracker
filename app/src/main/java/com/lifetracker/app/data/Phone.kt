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
    /** Workouts and weight, asked for on their own. */
    val MOVE = setOf(HealthPermission.getReadPermission(ExerciseSessionRecord::class), HealthPermission.getReadPermission(WeightRecord::class))
    val PULSE = setOf(HealthPermission.getReadPermission(RestingHeartRateRecord::class))
    val FOOD = setOf(HealthPermission.getReadPermission(NutritionRecord::class), HealthPermission.getReadPermission(HydrationRecord::class))
    enum class State { READY, INSTALL, NONE }
    fun state(c: Context) = when (HealthConnectClient.getSdkStatus(c)) { HealthConnectClient.SDK_AVAILABLE -> State.READY; HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> State.INSTALL; else -> State.NONE }
    fun installIntent() = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata"))
    fun manageIntent() = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
    suspend fun granted(c: Context): Set<String> = if (state(c) != State.READY) emptySet() else HealthConnectClient.getOrCreate(c).permissionController.getGrantedPermissions() intersect (WANT + FOOD + MOVE + PULSE)

    suspend fun read(c: Context, from: Int, to: Int, body: Boolean, food: Boolean, move: Boolean = false, pulse: Boolean = false): Map<Int, PhoneDay> { val ok = granted(c) intersect ((if (body) WANT else emptySet()) + (if (food) FOOD else emptySet()) + (if (move) MOVE else emptySet()) + (if (pulse) PULSE else emptySet())); check(ok.isNotEmpty()) { "not connected" }; val h = HealthConnectClient.getOrCreate(c); val out = HashMap<Int, PhoneDay>()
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
        if (HealthPermission.getReadPermission(WeightRecord::class) in ok) { var page: String? = null; val last = HashMap<Int, Pair<Instant, Double>>()
            do { val r = h.readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { x -> val d = x.time.atZone(x.zoneOffset ?: zone).toLocalDate().ep(); if (last[d]?.first?.isAfter(x.time) != true) last[d] = x.time to x.weight.inKilograms }; page = r.pageToken } while (page != null)
            last.forEach { (d, v) -> if (d in from..to && v.second in 20.0..400.0) out[d] = (out[d] ?: PhoneDay()).copy(weight = Math.round(v.second * 10) / 10.0) } }
        // several apps may write the same workout, so for each day only the one that knows most of it counts
        if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in ok) { var page: String? = null; val by = HashMap<Pair<Int, String>, ArrayList<Pair<Int, Int>>>()
            do { val r = h.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { x -> val min = java.time.Duration.between(x.startTime, x.endTime).toMinutes().toInt(); if (min in 5..1000) by.getOrPut(x.startTime.atZone(x.startZoneOffset ?: zone).toLocalDate().ep() to x.metadata.dataOrigin.packageName) { ArrayList() } += x.exerciseType to min }; page = r.pageToken } while (page != null)
            by.entries.groupBy { it.key.first }.forEach { (d, l) -> if (d in from..to) { val best = l.maxBy { e -> e.value.sumOf { it.second } }.value; out[d] = (out[d] ?: PhoneDay()).copy(sport = best.mapNotNull { SPORT[it.first] }, sportMin = best.sumOf { it.second }) } } }
        // the lowest of the day, when a watch and another app both write one
        if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in ok) { var page: String? = null; val by = HashMap<Int, Double>()
            do { val r = h.readRecords(ReadRecordsRequest(RestingHeartRateRecord::class, TimeRangeFilter.between(a, b), pageToken = page)); r.records.forEach { x -> by.merge(x.time.atZone(x.zoneOffset ?: zone).toLocalDate().ep(), x.beatsPerMinute.toDouble()) { p, q -> minOf(p, q) } }; page = r.pageToken } while (page != null)
            by.forEach { (d, v) -> if (d in from..to) out[d] = (out[d] ?: PhoneDay()).copy(heart = v) } }
        return out }
    /** Health Connect's kinds of exercise, by the names used here. Others count with their minutes only. */
    private val SPORT = mapOf(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING to "Outdoor running", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL to "Treadmill", ExerciseSessionRecord.EXERCISE_TYPE_WALKING to "Walking", ExerciseSessionRecord.EXERCISE_TYPE_BIKING to "Cycling", ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY to "Spinning", ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING to "Gym Full", ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING to "Weightlifting", ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS to "Calisthenics", ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING to "HIIT", ExerciseSessionRecord.EXERCISE_TYPE_YOGA to "Yoga", ExerciseSessionRecord.EXERCISE_TYPE_PILATES to "Pilates", ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING to "Stretching", ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL to "Swimming", ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER to "Swimming", ExerciseSessionRecord.EXERCISE_TYPE_HIKING to "Hiking", ExerciseSessionRecord.EXERCISE_TYPE_SOCCER to "Football", ExerciseSessionRecord.EXERCISE_TYPE_BASKETBALL to "Basketball", ExerciseSessionRecord.EXERCISE_TYPE_VOLLEYBALL to "Volleyball", ExerciseSessionRecord.EXERCISE_TYPE_TENNIS to "Tennis", ExerciseSessionRecord.EXERCISE_TYPE_TABLE_TENNIS to "Table tennis", ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON to "Badminton", ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL to "Elliptical", ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE to "Rowing machine", ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE to "Stair climber", ExerciseSessionRecord.EXERCISE_TYPE_DANCING to "Dancing", ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING to "Climbing", ExerciseSessionRecord.EXERCISE_TYPE_GYMNASTICS to "Gymnastics")
}
