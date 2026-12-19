package com.amlabstech.skim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.amlabstech.skim.data.OpenLinksIn
import com.amlabstech.skim.data.ZoomType
import platform.Foundation.NSURL
import platform.SafariServices.SFSafariViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

@Composable
actual fun rememberLinkOpener(): (url: String, sourceName: String, mode: OpenLinksIn, zoomType: ZoomType) -> Unit {
    return remember {
        { url, _, mode, _ ->
            val nsUrl = NSURL.URLWithString(url) ?: return@remember
            when (mode) {
                OpenLinksIn.Browser -> {
                    UIApplication.sharedApplication.openURL(
                        url = nsUrl,
                        options = emptyMap<Any?, Any>(),
                        completionHandler = null,
                    )
                }

                OpenLinksIn.InAppBrowser -> {
                    val rootController = topViewController()
                    if (rootController != null) {
                        val safari = SFSafariViewController(uRL = nsUrl)
                        rootController.presentViewController(safari, animated = true, completion = null)
                    } else {
                        UIApplication.sharedApplication.openURL(
                            url = nsUrl,
                            options = emptyMap<Any?, Any>(),
                            completionHandler = null,
                        )
                    }
                }
            }
        }
    }
}

private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller.presentedViewController
    }
    return controller
}