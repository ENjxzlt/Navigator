package app.navigator

import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.navigator.ui.BottomNav
import app.navigator.ui.LiveScreen
import app.navigator.ui.LocalColors
import app.navigator.ui.NavigatorTheme
import app.navigator.ui.SavedScreen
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
                val context = LocalContext.current
                var tab by rememberSaveable { mutableStateOf(Tab.Search) }
                BackHandler(enabled = tab != Tab.Search) { tab = Tab.Search }

                Column(Modifier.fillMaxSize().background(c.bg)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Crossfade(tab, label = "tab") { current ->
                            when (current) {
                                Tab.Search -> SearchScreen(
                                    onOpenLive = { tab = Tab.Live },
                                    onSearch = { from, to, _ ->
                                        Toast.makeText(
                                            context,
                                            "Suche $from → $to (Demo – keine Fahrplandaten angebunden)",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                                Tab.Saved -> SavedScreen(onOpenLive = { tab = Tab.Live })
                                Tab.Live -> LiveScreen(onBack = { tab = Tab.Search })
                                Tab.Tickets -> TicketsScreen()
                            }
                        }
                    }
                    BottomNav(tab, { tab = it })
                }
            }
        }
    }
}
