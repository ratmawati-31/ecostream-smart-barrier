package id.polbeng.ecostream

import android.app.Application
import org.osmdroid.config.Configuration

class EcoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
    }
}
