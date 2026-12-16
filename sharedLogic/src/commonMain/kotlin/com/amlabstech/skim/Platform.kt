package com.amlabstech.skim

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
