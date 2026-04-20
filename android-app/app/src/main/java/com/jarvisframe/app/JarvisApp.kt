package com.jarvisframe.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Root Application. Hilt generates the DI graph from this entry point.
 *
 * Keep this class tiny. Anything that looks like startup logic — BLE auto-connect,
 * migration checks, analytics — belongs in a dedicated initializer or a service,
 * not here. Application classes that balloon become the thing that always blocks
 * cold start.
 */
@HiltAndroidApp
class JarvisApp : Application()
