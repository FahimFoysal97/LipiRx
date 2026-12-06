package com.snehonir.lipirx.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.app_name
import com.snehonir.lipirx.ui.theme.Lipi
import org.jetbrains.compose.resources.stringResource

/**
 * Common application scaffold composable wrapping top navigation headers, bottom bars, and content padding.
 *
 * @param modifier Composable layout modifier.
 * @param title Header title text.
 * @param subtitle Optional header subtitle text.
 * @param onBack Back navigation click listener callback.
 * @param backContentDescription Back icon content description for accessibility.
 * @param topBarActions Custom trailing action composables in header.
 * @param bottomBar Custom bottom bar composable layout.
 * @param floatingActionButton Custom floating action button composable.
 * @param containerColor Background container color.
 * @param showTopBar Whether top header bar is visible.
 * @param content Screen content composable accepting scaffold padding values.
 */
@Composable
fun LipiRxScaffold(
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.app_name),
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = "",
    topBarActions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = Lipi.Background,
    showTopBar: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showTopBar) {
                AppHeader(
                    modifier = Modifier.statusBarsPadding(),
                    onBack = onBack,
                    backContentDescription = backContentDescription,
                    title = title,
                    subtitle = subtitle,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topBarActions()
                        }
                    }
                )
            }
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        containerColor = containerColor,
        content = content
    )
}
