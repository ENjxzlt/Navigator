package app.navigator

import android.app.Application
import app.navigator.data.DemoTimetable
import app.navigator.data.SavedStore
import app.navigator.data.TimetableSource

/** Minimaler Service-Locator: hier wird die Fahrplanquelle ausgetauscht. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        timetable = DemoTimetable()
        saved = SavedStore(this)
    }

    companion object {
        lateinit var timetable: TimetableSource
            private set
        lateinit var saved: SavedStore
            private set
    }
}
