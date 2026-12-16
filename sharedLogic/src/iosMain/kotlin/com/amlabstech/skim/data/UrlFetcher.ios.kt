package com.amlabstech.skim.data

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithURL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

actual suspend fun fetchUrlText(url: String): String = suspendCancellableCoroutine { cont ->
    val nsUrl = NSURL(string = url)
    val task = NSURLSession.sharedSession.dataTaskWithURL(nsUrl) { data: NSData?, _, error ->
        if (!cont.isActive) return@dataTaskWithURL
        if (error != null) {
            cont.resumeWithException(IllegalStateException(error.localizedDescription))
        } else {
            val text = data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }.orEmpty()
            cont.resume(text)
        }
    }
    cont.invokeOnCancellation { task.cancel() }
    task.resume()
}
