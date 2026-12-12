package app.navigator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.navigator.ui.BottomNav
import app.navigator.ui.LiveScreen
import app.navigator.ui.LocalColors
import app.navigator.ui.NavigatorTheme
import app.navigator.ui.ResultsScreen
import app.navigator.ui.SavedScreen
import app.navigator.ui.SearchModel
import app.navigator.ui.SearchScreen
import app.navigator.ui.Tab
import app.navigator.ui.TicketsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            NavigatorTheme {
                val c = LocalColors.current
                val scope = rememberCoroutineScope()
                val search = remember { SearchModel(App.timetable, scope) }
                var tab by rememberSaveable { mutableStateOf(Tab.Search) }
                val showResults = tab == Tab.Search && search.query != null

                BackHandler(enabled = showResults) { search.closeResults() }
                BackHandler(enabled = !showResults && tab != Tab.Search) { tab = Tab.Search }

                fun track(tripId: String) {
                    App.saved.setLive(tripId)
                    tab = Tab.Live
                }

                Column(Modifier.fillMaxSize().background(c.bg)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Crossfade(if (showResults) null else tab, label = "tab") { current ->
                            when (current) {
                                null -> ResultsScreen(
                                    search,
                                    onBack = { search.closeResults() },
                                    onTrack = { track(it.first.tripId) },
                                )
                                Tab.Search -> SearchScreen(search, onOpenLive = { tab = Tab.Live })
                                Tab.Saved -> SavedScreen(
                                    onOpenLive = ::track,
                                    onSearchRoute = { f, t -> search.searchRoute(f, t); tab = Tab.Search },
                                    onGoSearch = { tab = Tab.Search },
                                )
                                Tab.Live -> LiveScreen(onBack = { tab = Tab.Search })
                                Tab.Tickets -> TicketsScreen()
                            }
                        }
                    }
                    BottomNav(tab, { if (it == Tab.Search && tab == Tab.Search) search.closeResults(); tab = it })
                }
            }
        }
    }
}
