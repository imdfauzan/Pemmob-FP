package com.fauzan.navbuilding

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine

class MainActivity : FlutterActivity() {
    private var sensorChannelManager: SensorChannelManager? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        sensorChannelManager = SensorChannelManager(
            context = this,
            messenger = flutterEngine.dartExecutor.binaryMessenger,
        )
    }

    override fun onResume() {
        super.onResume()
        sensorChannelManager?.resumeAll()
    }

    override fun onPause() {
        sensorChannelManager?.pauseAll()
        super.onPause()
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine) {
        sensorChannelManager?.dispose()
        sensorChannelManager = null
        super.cleanUpFlutterEngine(flutterEngine)
    }
}
