@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.davoa.booknook.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.davoa.booknook.ui.catalog.BookDetailScreen
import com.davoa.booknook.ui.catalog.CatalogScreen
import com.davoa.booknook.ui.components.LocalNavAnimScope
import com.davoa.booknook.ui.components.LocalSharedScope
import com.davoa.booknook.ui.components.paperBackground
import com.davoa.booknook.ui.components.parchment
import com.davoa.booknook.ui.components.stitched
import androidx.compose.ui.draw.clip
import com.davoa.booknook.ui.library.LibraryScreen
import com.davoa.booknook.ui.reader.ReaderScreen
import com.davoa.booknook.ui.settings.SettingsScreen
import com.davoa.booknook.ui.theme.LocalBookPalette

/** Space that tab screens must leave at the bottom for the floating navigation bar. */
val LocalBottomBarSpace = compositionLocalOf { 0.dp }

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("library", "Полки", Icons.Outlined.LocalLibrary),
    Tab("catalog", "Каталог", Icons.Outlined.AutoStories),
    Tab("settings", "Настройки", Icons.Outlined.Tune),
)

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AnimatedContentScope.Scoped(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimScope provides this, content = content)
}

@Composable
fun BookNookRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barSpace: Dp = navInset + 92.dp

    Box(
        Modifier
            .fillMaxSize()
            .paperBackground()
    ) {
        CompositionLocalProvider(LocalBottomBarSpace provides barSpace) {
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalSharedScope provides this) {
                    NavHost(
                        navController = nav,
                        startDestination = "library",
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.97f) },
                        exitTransition = { fadeOut(tween(220)) },
                        popEnterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 1.03f) },
                        popExitTransition = { fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.97f) },
                    ) {
                        composable("library") {
                            Scoped {
                                LibraryScreen(
                                    onOpen = { nav.navigate("reader/$it") },
                                    onOpenCatalog = { nav.switchTab("catalog") },
                                )
                            }
                        }
                        composable("catalog") {
                            Scoped { CatalogScreen(onOpenDetail = { nav.navigate("detail") }) }
                        }
                        composable("detail") {
                            Scoped {
                                BookDetailScreen(
                                    onBack = { nav.popBackStack() },
                                    onRead = { id ->
                                        nav.navigate("reader/$id") { popUpTo("catalog") }
                                    },
                                )
                            }
                        }
                        composable("settings") {
                            Scoped { SettingsScreen() }
                        }
                        composable(
                            "reader/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType }),
                            enterTransition = {
                                fadeIn(tween(380)) + scaleIn(tween(450, easing = FastOutSlowInEasing), initialScale = 0.82f)
                            },
                            popExitTransition = {
                                fadeOut(tween(260)) + scaleOut(tween(300), targetScale = 0.86f)
                            },
                        ) { e ->
                            Scoped {
                                ReaderScreen(
                                    bookId = e.arguments?.getString("id").orEmpty(),
                                    onBack = { nav.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBar,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingNavBar(current = route, onSelect = { nav.switchTab(it) })
        }
    }
}

@Composable
private fun FloatingNavBar(current: String?, onSelect: (String) -> Unit) {
    val palette = LocalBookPalette.current
    val shape = RoundedCornerShape(30.dp)
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .parchment(
                top = palette.leather,
                bottom = palette.leatherDark,
                stain = Color(0xFF000000),
                fiber = palette.onLeather,
                edge = Color(0xFF000000),
                dark = true,
                seed = 5,
                edgeBurn = false,
            )
            .stitched(palette.gold.copy(alpha = 0.7f), corner = 30.dp, inset = 5.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        tabs.forEach { tab ->
            NavItem(tab, selected = current == tab.route, onClick = { onSelect(tab.route) })
        }
    }
}

@Composable
private fun NavItem(tab: Tab, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalBookPalette.current
    val bg by animateColorAsState(
        if (selected) palette.gold.copy(alpha = 0.22f) else Color.Transparent,
        tween(250),
        label = "navBg",
    )
    val tint by animateColorAsState(
        if (selected) palette.goldLight else palette.onLeather.copy(alpha = 0.62f),
        tween(250),
        label = "navTint",
    )
    val scale by animateFloatAsState(
        if (selected) 1.14f else 1f,
        spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "navScale",
    )
    Column(
        Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .background(bg, RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
        Text(tab.label, style = MaterialTheme.typography.labelMedium, color = tint, modifier = Modifier.padding(top = 2.dp))
    }
}
