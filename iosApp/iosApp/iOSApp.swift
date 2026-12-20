import BackgroundTasks
import SharedUI
import SwiftUI
import UserNotifications

private let feedRefreshTaskIdentifier = "com.amlabstech.skim.feedRefresh"

final class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let userInfo = response.notification.request.content.userInfo
        let itemId = (userInfo["itemId"] as? NSNumber)?.int64Value ?? 0
        let link = (userInfo["link"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""

        Task {
            if itemId > 0 {
                try? await SkimDatabase_iosKt.getSourceRepository().markRead(itemId: itemId)
            }
            if let url = URL(string: link), !link.isEmpty {
                await MainActor.run {
                    UIApplication.shared.open(url)
                }
            }
            completionHandler()
        }
    }
}

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase
    private let notificationDelegate = NotificationDelegate()

    init() {
        UNUserNotificationCenter.current().delegate = notificationDelegate

        BGTaskScheduler.shared.register(
            forTaskWithIdentifier: feedRefreshTaskIdentifier,
            using: nil
        ) { task in
            guard let refreshTask = task as? BGAppRefreshTask else {
                task.setTaskCompleted(success: false)
                return
            }
            handleFeedRefresh(task: refreshTask)
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        .onChange(of: scenePhase) { newPhase in
            if newPhase == .background {
                scheduleFeedRefresh()
            }
        }
    }
}

private func scheduleFeedRefresh() {
    let repository = SkimDatabase_iosKt.getSourceRepository()
    let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)

    Task {
        let earliestBeginDate: Date
        if let nextMillis = try? await repository.nextRefreshTimeMillis(nowMillis: nowMillis) {
            let nextDate = Date(timeIntervalSince1970: Double(nextMillis.int64Value) / 1000.0)
            earliestBeginDate = max(nextDate, Date(timeIntervalSinceNow: 15 * 60))
        } else {
            earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
        }

        let request = BGAppRefreshTaskRequest(identifier: feedRefreshTaskIdentifier)
        request.earliestBeginDate = earliestBeginDate
        do {
            try BGTaskScheduler.shared.submit(request)
        } catch {
            print("Failed to schedule feed refresh: \(error)")
        }
    }
}

private func handleFeedRefresh(task: BGAppRefreshTask) {
    scheduleFeedRefresh()

    let refreshJob = Task {
        let repository = SkimDatabase_iosKt.getSourceRepository()
        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        do {
            _ = try await repository.refreshDueSources(
                nowMillis: nowMillis,
                notifyNewArticles: true
            )
            task.setTaskCompleted(success: true)
        } catch {
            task.setTaskCompleted(success: false)
        }
    }

    task.expirationHandler = {
        refreshJob.cancel()
    }
}