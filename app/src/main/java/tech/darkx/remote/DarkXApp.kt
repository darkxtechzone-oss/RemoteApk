package tech.darkx.remote

import android.app.Application
import tech.darkx.remote.data.DeviceStore
import tech.darkx.remote.net.NsdDiscovery
import tech.darkx.remote.net.SsdpDiscovery

/** Minimal manual dependency container (no DI framework needed at this size). */
class AppContainer(app: Application) {
    val store = DeviceStore(app)
    val nsd = NsdDiscovery(app)
    val ssdp = SsdpDiscovery(app)
}

class DarkXApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
