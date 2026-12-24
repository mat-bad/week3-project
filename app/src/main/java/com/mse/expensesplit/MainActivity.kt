package com.mse.expensesplit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mse.expensesplit.ui.screens.GroupScreen
import com.mse.expensesplit.ui.screens.HomeScreen
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExpenseSplitTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(onGroupClick = { groupId ->
                            navController.navigate("group/$groupId")
                        })
                    }
                    composable("group/{groupId}") { backStackEntry ->
                        GroupScreen(
                            groupId = backStackEntry.arguments?.getString("groupId") ?: "",
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
