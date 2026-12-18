package org.spotube.spotube.modules.rivo_connect

import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands

@Composable
fun RivoConnectScreen(
    navigationCommands: NavigationCommands,
    viewModel: RivoConnectViewModel = koinViewModel(),
) {
    RivoProfileScreen(
        navigationCommands = navigationCommands,
        viewModel = viewModel,
    )
}
