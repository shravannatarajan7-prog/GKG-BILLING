package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CustomerCatalogScreen
import com.example.ui.screens.POSBillingScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Initialize database and repository references locally
                val context = LocalContext.current
                val database = remember { AppDatabase.getDatabase(context) }
                val repository = remember { AppRepository(database) }
                
                // Get or create shared ViewModel using custom factory
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModelFactory(repository)
                )

                var currentNavigationIndex by remember { mutableStateOf(0) } // 0: Catalog, 1: POS, 2: Admin

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Store,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Guru Krupa Gifts",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            },
                            actions = {
                                var isQuickSyncing by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = {
                                        isQuickSyncing = true
                                        viewModel.triggerMockSync { msg ->
                                            isQuickSyncing = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = !isQuickSyncing,
                                    modifier = Modifier.testTag("shortcut_sync_button")
                                ) {
                                    if (isQuickSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Sync,
                                            contentDescription = "Sync Central Store Records"
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            modifier = Modifier.testTag("main_navigation_bar")
                        ) {
                            // Catalog tab item
                            NavigationBarItem(
                                selected = currentNavigationIndex == 0,
                                onClick = { currentNavigationIndex = 0 },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = "Digital Catalog"
                                    )
                                },
                                label = { Text("Catalog") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("nav_catalog_tab")
                            )

                            // POS billing terminal tab item
                            NavigationBarItem(
                                selected = currentNavigationIndex == 1,
                                onClick = { currentNavigationIndex = 1 },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.PointOfSale,
                                        contentDescription = "POS Bill"
                                    )
                                },
                                label = { Text("POS Terminal") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("nav_pos_tab")
                            )

                            // Admin & Telemetry Tab Item
                            NavigationBarItem(
                                selected = currentNavigationIndex == 2,
                                onClick = { currentNavigationIndex = 2 },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Admin & Stats Dashboard"
                                    )
                                },
                                label = { Text("Admin Panel") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("nav_admin_tab")
                            )
                        }
                    }
                ) { innerPadding ->
                    // Immersive sub-layout container keeping window insets safely calculated
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentNavigationIndex) {
                            0 -> CustomerCatalogScreen(viewModel = viewModel)
                            1 -> POSBillingScreen(viewModel = viewModel)
                            2 -> AdminDashboardScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
