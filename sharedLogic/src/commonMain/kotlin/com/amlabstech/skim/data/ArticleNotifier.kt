package com.amlabstech.skim.data

/** Posts a local notification for a newly fetched unread article. */
expect fun notifyNewArticle(sourceName: String, title: String)