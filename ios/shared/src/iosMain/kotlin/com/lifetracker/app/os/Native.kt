@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
package com.lifetracker.app.os

import com.lifetracker.app.engine.*
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.HealthKit.*
import platform.LocalAuthentication.*
import platform.Photos.*
import platform.UIKit.*
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UserNotifications.*
import platform.darwin.*
import platform.posix.memcpy

fun ByteArray.data(): NSData = if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
fun NSData.copied(): ByteArray = ByteArray(length.toInt()).also { b -> if (b.isNotEmpty()) b.usePinned { memcpy(it.addressOf(0), bytes, length) } }
private fun main(f: () -> Unit) = dispatch_async(dispatch_get_main_queue(), f)
private fun date(ms: Long) = NSDate.dateWithTimeIntervalSince1970(ms / 1000.0)
private fun NSDate.ms() = (timeIntervalSince1970 * 1000).toLong()

/** Talks to the page that holds the app, which decides about the colour of the clock. */
object Bars { var light = false; var changed: (() -> Unit)? = null }

actual object Native {
    actual val version: String = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "1.0"
    actual val phone = true
    actual fun millis() = NSDate().ms()
    actual fun uptime() = (NSProcessInfo.processInfo.systemUptime * 1000).toLong()
    actual fun offset(at: Long): Long = NSTimeZone.localTimeZone.secondsFromGMTForDate(date(at)) * 1000L

    // ---------- files and small settings ----------
    private val fm = NSFileManager.defaultManager
    private val root: String by lazy { val p = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/LifeTracker"; fm.createDirectoryAtPath("$p/copies", true, null, null); p }
    actual fun read(name: String): String? = if (fm.fileExistsAtPath("$root/$name")) NSString.stringWithContentsOfFile("$root/$name", NSUTF8StringEncoding, null) ?: error("The file can't be read") else null
    actual fun write(name: String, text: String): Boolean = NSString.create(string = text).writeToFile("$root/$name", true, NSUTF8StringEncoding, null)
    actual fun list(folder: String): List<Found> = (fm.contentsOfDirectoryAtPath("$root/$folder", null) ?: emptyList<Any?>()).mapNotNull { n -> val a = fm.attributesOfItemAtPath("$root/$folder/$n", null) ?: return@mapNotNull null; Found("$n", (a[NSFileSize] as? NSNumber)?.longLongValue ?: 0, (a[NSFileModificationDate] as? NSDate)?.ms() ?: 0) }
    actual fun delete(name: String) { fm.removeItemAtPath("$root/$name", null) }
    private val prefs = NSUserDefaults(suiteName = "lifetracker.app")
    actual fun get(k: String) = prefs.stringForKey(k)
    actual fun set(k: String, v: String?) { if (v == null) prefs.removeObjectForKey(k) else prefs.setObject(v, k) }
    actual fun keys(): Set<String> = prefs.persistentDomainForName("lifetracker.app")?.keys?.mapNotNull { it as? String }?.toSet() ?: emptySet()
    actual fun asset(name: String): String = NSString.stringWithContentsOfFile(NSBundle.mainBundle.pathForResource(name.substringBeforeLast('.'), name.substringAfterLast('.')) ?: error("$name is missing"), NSUTF8StringEncoding, null) ?: error("$name is empty")

    // ---------- other apps ----------
    private fun top(): UIViewController? { var v = UIApplication.sharedApplication.windows.mapNotNull { it as? UIWindow }.let { l -> l.firstOrNull { it.isKeyWindow() } ?: l.firstOrNull() }?.rootViewController; while (v?.presentedViewController != null) v = v.presentedViewController; return v }
    private fun hand(items: List<Any>) = main { val t = top() ?: return@main; val v = UIActivityViewController(items, null); v.popoverPresentationController?.let { p -> p.sourceView = t.view; p.sourceRect = t.view.bounds }; t.presentViewController(v, true, null) }
    actual fun shareText(text: String) = hand(listOf(text))
    actual fun shareFile(name: String, bytes: ByteArray) { val u = NSURL.fileURLWithPath(NSTemporaryDirectory() + name); if (bytes.data().writeToURL(u, true)) hand(listOf(u)) }
    private var picker: Picked? = null
    private class Picked(val done: (ByteArray?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol { override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) { done((didPickDocumentsAtURLs.firstOrNull() as? NSURL)?.let { NSData.dataWithContentsOfURL(it)?.copied() }) }; override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = done(null) }
    actual fun pickFile(done: (ByteArray?) -> Unit) = main { val d = Picked(done); picker = d; val v = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true); v.delegate = d; top()?.presentViewController(v, true, null) }
    actual fun savePicture(png: ByteArray, done: (Boolean) -> Unit) { PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { s -> if (s != PHAuthorizationStatusAuthorized && s != PHAuthorizationStatusLimited) main { done(false) } else PHPhotoLibrary.sharedPhotoLibrary().performChanges({ UIImage.imageWithData(png.data())?.let { PHAssetChangeRequest.creationRequestForAssetFromImage(it) } }) { ok, _ -> main { done(ok) } } } }
    actual fun openSettings() { NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null) } }

    // ---------- notifications ----------
    private val notes get() = UNUserNotificationCenter.currentNotificationCenter()
    actual fun askNotes(done: (Boolean) -> Unit) = notes.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { ok, _ -> main { set("notesok", if (ok) "1" else "0"); done(ok) } }
    actual fun plan(l: List<Planned>) { notes.removeAllPendingNotificationRequests(); l.take(60).forEach { p -> val d = p.day.date(); val c = UNMutableNotificationContent().apply { setTitle(p.title); setBody(p.text); setUserInfo(mapOf<Any?, Any?>("go" to p.open)); setSound(UNNotificationSound.defaultSound) }
        val w = NSDateComponents().apply { year = d.year.toLong(); month = d.monthValue.toLong(); day = d.dayOfMonth.toLong(); hour = (p.minute / 60).toLong(); minute = (p.minute % 60).toLong() }; notes.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("day${p.day}", c, UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(w, false)), null) } }

    // ---------- the phone itself ----------
    actual fun bars(light: Boolean) { if (Bars.light != light) { Bars.light = light; Bars.changed?.invoke() } }
    actual fun awake(on: Boolean) { UIApplication.sharedApplication.idleTimerDisabled = on }
    actual fun canLock() = LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, null)
    actual fun askLock(title: String, done: (Boolean) -> Unit) = LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, title) { ok, _ -> main { done(ok) } }
    actual fun icon(name: String?) { if (UIApplication.sharedApplication.supportsAlternateIcons) UIApplication.sharedApplication.setAlternateIconName(name, null) }
    actual fun iconNow(): String? = UIApplication.sharedApplication.alternateIconName

    // ---------- Apple Health ----------
    private val store by lazy { HKHealthStore() }
    actual val health: Boolean get() = HKHealthStore.isHealthDataAvailable()
    private fun q(id: String?) = HKQuantityType.quantityTypeForIdentifier(id)!!
    private val steps get() = q(HKQuantityTypeIdentifierStepCount); private val sleep get() = HKObjectType.categoryTypeForIdentifier(HKCategoryTypeIdentifierSleepAnalysis)!!
    private val eaten get() = listOf(q(HKQuantityTypeIdentifierDietaryEnergyConsumed) to HKUnit.kilocalorieUnit(), q(HKQuantityTypeIdentifierDietaryCarbohydrates) to HKUnit.gramUnit(), q(HKQuantityTypeIdentifierDietaryFatTotal) to HKUnit.gramUnit(), q(HKQuantityTypeIdentifierDietaryProtein) to HKUnit.gramUnit(), q(HKQuantityTypeIdentifierDietaryWater) to HKUnit.literUnit())
    /** Apple never tells an app whether reading was refused, only that the question was answered. */
    actual fun askHealth(food: Boolean, done: (Boolean) -> Unit) = store.requestAuthorizationToShareTypes(null, if (food) eaten.map { it.first }.toSet() else setOf<HKObjectType>(steps, sleep)) { ok, _ -> main { done(ok) } }
    private fun midnight(day: Int): NSDate { val d = day.date(); return NSCalendar.currentCalendar.dateFromComponents(NSDateComponents().apply { year = d.year.toLong(); month = d.monthValue.toLong(); this.day = d.dayOfMonth.toLong() })!! }
    actual fun readHealth(from: Int, to: Int, body: Boolean, food: Boolean, done: (Map<Int, HealthDay>?, List<LongArray>) -> Unit) { if (!health) return done(null, emptyList()); val a = midnight(from); val b = midnight(to + 1); val span = HKQuery.predicateForSamplesWithStartDate(a, b, HKQueryOptionStrictStartDate); val one = NSDateComponents().apply { day = 1 }
        val want = (if (body) listOf(steps to HKUnit.countUnit()) else emptyList()) + (if (food) eaten else emptyList()); val got = HashMap<Pair<Int, String>, Double>(); val nights = ArrayList<LongArray>(); var left = want.size + if (body) 1 else 0; var bad = false
        fun end() { if (--left > 0) return; if (bad && got.isEmpty()) return done(null, emptyList()); val days = got.keys.map { it.first }.toSet(); fun v(d: Int, t: HKQuantityType) = got[d to t.identifier]
            done(days.associateWith { d -> HealthDay(v(d, steps), v(d, eaten[0].first), v(d, eaten[1].first), v(d, eaten[2].first), v(d, eaten[3].first), v(d, eaten[4].first)?.times(1000)) }, nights) }
        // Apple adds up what the phone and the watch counted without counting anything twice
        want.forEach { (t, unit) -> val query = HKStatisticsCollectionQuery(t, span, HKStatisticsOptionCumulativeSum, a, one); query.initialResultsHandler = { _, r, e -> main { if (e != null || r == null) bad = true else r.enumerateStatisticsFromDate(a, b) { s, _ -> s?.sumQuantity()?.doubleValueForUnit(unit)?.let { x -> if (x > 0) got[localMillis(s.startDate.ms()).floorDiv(86400000L).toInt() to t.identifier] = kotlin.math.round(x * 1000) / 1000 } }; end() } }; store.executeQuery(query) }
        if (body) store.executeQuery(HKSampleQuery(sleep, HKQuery.predicateForSamplesWithStartDate(date(a.ms() - 14 * 3600000L), b, HKQueryOptionNone), HKObjectQueryNoLimit, null) { _, l, e -> main { if (e != null) bad = true else l?.forEach { s -> (s as? HKCategorySample)?.takeIf { it.value != HKCategoryValueSleepAnalysisInBed && it.value != HKCategoryValueSleepAnalysisAwake }?.let { nights += longArrayOf(it.startDate.ms(), it.endDate.ms()) } }; end() } }) }
}
