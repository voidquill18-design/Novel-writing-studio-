package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector

object StudioRoutes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val WRITING = "writing"
    const val VAULT = "vault"
    const val AUTHOR = "author"

    const val INTELLIGENCE = "intelligence"
    const val PRODUCTIVITY = "productivity"
    const val REFERENCE = "reference"
    const val RESEARCH = "research"
    const val AI_STUDIO = "ai_studio"
    const val BACKUP = "backup"
}

data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val PrimaryDestinations = listOf(
    TopLevelDestination(StudioRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(StudioRoutes.LIBRARY, "Library", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    TopLevelDestination(StudioRoutes.WRITING, "Writing", Icons.Filled.EditNote, Icons.Outlined.EditNote),
    TopLevelDestination(StudioRoutes.VAULT, "Story Vault", Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    TopLevelDestination(StudioRoutes.AUTHOR, "Author", Icons.Filled.Person, Icons.Outlined.Person)
)
