package com.tehnalog.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tehnalog.app.AppContainer
import com.tehnalog.app.ui.clients.ClientDetailScreen
import com.tehnalog.app.ui.clients.ClientDetailViewModel
import com.tehnalog.app.ui.clients.ClientEditScreen
import com.tehnalog.app.ui.clients.ClientEditViewModel
import com.tehnalog.app.ui.clients.ClientsScreen
import com.tehnalog.app.ui.clients.ClientsViewModel
import com.tehnalog.app.ui.orders.OrderDetailScreen
import com.tehnalog.app.ui.orders.OrderDetailViewModel
import com.tehnalog.app.ui.orders.OrderEditScreen
import com.tehnalog.app.ui.orders.OrderEditViewModel
import com.tehnalog.app.ui.orders.OrdersScreen
import com.tehnalog.app.ui.orders.OrdersViewModel
import com.tehnalog.app.ui.settings.SettingsScreen
import com.tehnalog.app.ui.settings.SettingsViewModel

object Routes {
    const val ORDERS = "orders"
    const val CLIENTS = "clients"
    const val SETTINGS = "settings"

    const val ORDER_DETAIL = "order/{id}"
    const val ORDER_EDIT = "order_edit?id={id}&clientId={clientId}"
    const val CLIENT_DETAIL = "client/{id}"
    const val CLIENT_EDIT = "client_edit?id={id}"

    fun orderDetail(id: Long) = "order/$id"
    fun orderEdit(id: Long? = null, clientId: Long? = null) = "order_edit?id=${id ?: -1}&clientId=${clientId ?: -1}"
    fun clientDetail(id: Long) = "client/$id"
    fun clientEdit(id: Long? = null) = "client_edit?id=${id ?: -1}"
}

private enum class TopLevel(val route: String, val label: String, val icon: ImageVector) {
    ORDERS(Routes.ORDERS, "Nalozi", Icons.AutoMirrored.Filled.Assignment),
    CLIENTS(Routes.CLIENTS, "Klijenti", Icons.Filled.People),
    SETTINGS(Routes.SETTINGS, "Podešavanja", Icons.Filled.Settings),
}

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val bottomBar: @Composable () -> Unit = { AppBottomBar(nav) }
    val repo = container.repository

    NavHost(navController = nav, startDestination = Routes.ORDERS) {

        composable(Routes.ORDERS) {
            val vm: OrdersViewModel = viewModel { OrdersViewModel(repo) }
            OrdersScreen(
                vm = vm,
                bottomBar = bottomBar,
                onOpenOrder = { nav.navigate(Routes.orderDetail(it)) },
                onNewOrder = { nav.navigate(Routes.orderEdit()) },
            )
        }

        composable(Routes.CLIENTS) {
            val vm: ClientsViewModel = viewModel { ClientsViewModel(repo) }
            ClientsScreen(
                vm = vm,
                bottomBar = bottomBar,
                onOpenClient = { nav.navigate(Routes.clientDetail(it)) },
                onNewClient = { nav.navigate(Routes.clientEdit()) },
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel {
                SettingsViewModel(repo, container.backupManager, container.settings)
            }
            SettingsScreen(vm = vm, bottomBar = bottomBar)
        }

        composable(
            Routes.ORDER_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val vm: OrderDetailViewModel = viewModel { OrderDetailViewModel(repo, container.settings, id) }
            OrderDetailScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate(Routes.orderEdit(id = it)) },
                onOpenClient = { nav.navigate(Routes.clientDetail(it)) },
            )
        }

        composable(
            Routes.ORDER_EDIT,
            arguments = listOf(
                navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                navArgument("clientId") { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("id")?.takeIf { it > 0 }
            val clientId = entry.arguments?.getLong("clientId")?.takeIf { it > 0 }
            val vm: OrderEditViewModel = viewModel { OrderEditViewModel(repo, id, clientId) }
            OrderEditScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onSaved = { savedId, wasNew ->
                    if (wasNew) {
                        nav.navigate(Routes.orderDetail(savedId)) {
                            popUpTo(Routes.ORDER_EDIT) { inclusive = true }
                        }
                    } else {
                        nav.popBackStack()
                    }
                },
            )
        }

        composable(
            Routes.CLIENT_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val vm: ClientDetailViewModel = viewModel { ClientDetailViewModel(repo, id) }
            ClientDetailScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate(Routes.clientEdit(it)) },
                onOpenOrder = { nav.navigate(Routes.orderDetail(it)) },
                onNewOrder = { nav.navigate(Routes.orderEdit(clientId = it)) },
            )
        }

        composable(
            Routes.CLIENT_EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
        ) { entry ->
            val id = entry.arguments?.getLong("id")?.takeIf { it > 0 }
            val vm: ClientEditViewModel = viewModel { ClientEditViewModel(repo, id) }
            ClientEditScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onSaved = { savedId, wasNew ->
                    if (wasNew) {
                        nav.navigate(Routes.clientDetail(savedId)) {
                            popUpTo(Routes.CLIENT_EDIT) { inclusive = true }
                        }
                    } else {
                        nav.popBackStack()
                    }
                },
            )
        }
    }
}

@Composable
private fun AppBottomBar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    NavigationBar {
        TopLevel.entries.forEach { dest ->
            NavigationBarItem(
                selected = current == dest.route,
                onClick = {
                    if (current != dest.route) {
                        nav.navigate(dest.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(dest.label) },
            )
        }
    }
}
