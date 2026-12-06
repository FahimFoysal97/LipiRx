package com.snehonir.lipirx.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList

/**
 * State-backed navigator managing back-stack state across Navigation 3 destinations.
 *
 * @param startDestination Initial root destination key.
 */
class AppNavigator(
    startDestination: AppNavKey = AppNavKey.Home
) {
    /** Back-stack list of Navigation 3 destination keys. */
    val backStack: SnapshotStateList<AppNavKey> = mutableStateListOf(startDestination)

    /** Currently active destination key at top of back-stack. */
    val currentKey: AppNavKey
        get() = backStack.lastOrNull() ?: AppNavKey.Home

    /** True if back-stack contains popable child destinations. */
    val canGoBack: Boolean
        get() = backStack.size > 1

    fun goTo(destination: AppNavKey) {
        if (backStack.lastOrNull() != destination) {
            backStack.add(destination)
        }
    }

    fun goBack(): Boolean {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
            return true
        }
        return false
    }

    fun replaceTop(destination: AppNavKey) {
        if (backStack.isNotEmpty()) {
            backStack.removeLastOrNull()
        }
        backStack.add(destination)
    }

    fun popToHome() {
        while (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }
}

@Composable
fun rememberAppNavigator(
    startDestination: AppNavKey = AppNavKey.Home
): AppNavigator {
    val saver = Saver<AppNavigator, ArrayList<String>>(
        save = { navigator ->
            ArrayList(navigator.backStack.map { it.toRouteString() })
        },
        restore = { savedRoutes ->
            val keys = savedRoutes.map { AppNavKey.fromRouteString(it) }
            AppNavigator(startDestination).apply {
                backStack.clear()
                backStack.addAll(keys.ifEmpty { listOf(startDestination) })
            }
        }
    )
    return rememberSaveable(inputs = arrayOf(startDestination.toRouteString()), saver = saver) {
        AppNavigator(startDestination)
    }
}
