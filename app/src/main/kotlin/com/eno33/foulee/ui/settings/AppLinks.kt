package com.eno33.foulee.ui.settings

import java.util.Locale

/** The fixed addresses of the About page, as iOS `AppLinks`: never built from input. */
internal data class AppLinks(val privacy: String, val support: String, val source: String)

private const val SOURCE = "https://github.com/getfoulee/android"

private val French = AppLinks("https://getfoulee.app/confidentialite", "https://getfoulee.app/assistance", SOURCE)
private val English = AppLinks("https://getfoulee.app/en/privacy", "https://getfoulee.app/en/support", SOURCE)

internal fun appLinks(locale: Locale): AppLinks = if (locale.language == "fr") French else English
