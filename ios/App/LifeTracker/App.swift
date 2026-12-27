import SwiftUI
import Shared
import UserNotifications

/// Holds the shared app and gives it the parts only an app itself can control: the clock's colour, coming and going, and tapped notifications.
final class Holder: UIViewController {
    private let page = LifeTracker.shared.page()
    override func viewDidLoad() {
        super.viewDidLoad()
        addChild(page); page.view.frame = view.bounds; page.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]; view.addSubview(page.view); page.didMove(toParent: self)
        LifeTracker.shared.barsChanged { [weak self] in DispatchQueue.main.async { self?.setNeedsStatusBarAppearanceUpdate() } }
    }
    override var preferredStatusBarStyle: UIStatusBarStyle { LifeTracker.shared.lightBars ? .lightContent : .darkContent }
    override var childForStatusBarStyle: UIViewController? { nil }
}
@main final class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    var window: UIWindow?
    func application(_ app: UIApplication, didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        window = UIWindow(frame: UIScreen.main.bounds); window?.rootViewController = Holder(); window?.makeKeyAndVisible(); return true
    }
    func applicationDidBecomeActive(_ app: UIApplication) { LifeTracker.shared.came() }
    func applicationDidEnterBackground(_ app: UIApplication) { LifeTracker.shared.went() }
    func applicationWillTerminate(_ app: UIApplication) { LifeTracker.shared.went() }
    func userNotificationCenter(_ c: UNUserNotificationCenter, didReceive r: UNNotificationResponse, withCompletionHandler done: @escaping () -> Void) { if let go = r.notification.request.content.userInfo["go"] as? String { LifeTracker.shared.open(where: go) }; done() }
}
