package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.RecipeDisplay
import com.example.ui.components.ErrorBannerCard
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.RecipeDetailSheet
import com.example.ui.screens.RecipeEditorSheet
import com.example.ui.screens.RecipesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShoppingScreen
import com.example.ui.screens.UserProfileDialog
import com.example.ui.screens.WheelScreen
import com.example.viewmodel.MutfakViewModel

private enum class MutfakTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    INVENTORY("Mutfak", Icons.Filled.Kitchen, Icons.Outlined.Kitchen, "nav_inventory"),
    RECIPES("Tarif", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_recipes"),
    WHEEL("Çark", Icons.Filled.Casino, Icons.Outlined.Casino, "nav_wheel"),
    DISCOVER("Keşfet", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    SHOPPING("Liste", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_shopping"),
    SETTINGS("Ayar", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun MutfakApp(
    viewModel: MutfakViewModel,
    onSignOut: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(MutfakTab.INVENTORY) }
    var selectedRecipeId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingRecipe by remember { mutableStateOf<RecipeDisplay?>(null) }
    var viewingUserProfile by remember { mutableStateOf<Pair<String, String>?>(null) }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val shopping by viewModel.shopping.collectAsStateWithLifecycle()
    val rankedRecipes by viewModel.rankedRecipes.collectAsStateWithLifecycle()
    val allCommunityRecipes by viewModel.allCommunityRecipes.collectAsStateWithLifecycle()
    val allVisibleCooks by viewModel.allVisibleCooks.collectAsStateWithLifecycle()
    val myLikes by viewModel.myLikes.collectAsStateWithLifecycle()
    val myRatings by viewModel.myRatings.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val isModerator by viewModel.isModerator.collectAsStateWithLifecycle()
    val gamification by viewModel.gamification.collectAsStateWithLifecycle()
    val weeklyLeaderboard by viewModel.weeklyLeaderboard.collectAsStateWithLifecycle()
    val monthlyLeaderboard by viewModel.monthlyLeaderboard.collectAsStateWithLifecycle()
    val trendingRecipeId by viewModel.trendingRecipeId.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val autoSuggestions by viewModel.autoSuggestions.collectAsStateWithLifecycle()
    val wikimediaImages by viewModel.wikimediaImages.collectAsStateWithLifecycle()
    val aiGeneratedImages by viewModel.aiGeneratedImages.collectAsStateWithLifecycle()
    val generatingAiId by viewModel.generatingImageRecipeId.collectAsStateWithLifecycle()
    val barcodeState by viewModel.barcodeState.collectAsStateWithLifecycle()
    val cookVerifyState by viewModel.cookVerifyState.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val selectedRecipe = remember(selectedRecipeId, rankedRecipes) {
        selectedRecipeId?.let { id -> rankedRecipes.firstOrNull { it.id == id } }
    }

    LaunchedEffect(selectedRecipe?.id) {
        val rec = selectedRecipe
        if (rec != null) {
            viewModel.startObservingComments(rec)
            viewModel.getSavedOrCachedAiRecipeImage(rec.id)
            if (userSettings.showImages && rec.photoBase64.isNullOrBlank() && !rec.wikimediaQuery.isNullOrBlank()) {
                viewModel.ensureWikimediaImage("rec_${rec.id}", rec.wikimediaQuery)
            }
        } else {
            viewModel.stopObservingComments()
        }
    }

    val pendingModCount = remember(allVisibleCooks, reports, isModerator) {
        if (!isModerator) 0
        else allVisibleCooks.count { it.verification == "bekliyor" } + reports.count { it.status == "acik" }
    }

    val openShopCount = remember(shopping) { shopping.count { !it.done } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MutfakTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        openShopCount = openShopCount,
                                        pendingModCount = pendingModCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MutfakTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        openShopCount = openShopCount,
                                        pendingModCount = pendingModCount
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        if (!errorBanner.isNullOrBlank()) {
                            ErrorBannerCard(
                                message = errorBanner!!,
                                onDismiss = viewModel::dismissErrorBanner,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (currentTab) {
                                MutfakTab.INVENTORY -> InventoryScreen(
                                    inventory = inventory,
                                    showImages = userSettings.showImages,
                                    wikimediaImages = wikimediaImages,
                                    barcodeState = barcodeState,
                                    onEnsureImage = viewModel::ensureWikimediaImage,
                                    onCycleImage = viewModel::cycleWikimediaImage,
                                    onLookupBarcode = viewModel::lookupBarcode,
                                    onResetBarcode = viewModel::resetBarcodeState,
                                    onAddItem = viewModel::addInventoryItem,
                                    onAdjustGrams = viewModel::adjustInventoryGrams,
                                    onRemoveItem = viewModel::removeInventoryItem,
                                    onSeedStarterPantry = viewModel::seedStarterPantry
                                )

                                MutfakTab.RECIPES -> RecipesScreen(
                                    rankedRecipes = rankedRecipes,
                                    currentUserId = viewModel.uid,
                                    myLikes = myLikes,
                                    showImages = userSettings.showImages,
                                    wikimediaImages = wikimediaImages,
                                    aiGeneratedImages = aiGeneratedImages,
                                    onEnsureImage = viewModel::ensureWikimediaImage,
                                    onCycleImage = viewModel::cycleWikimediaImage,
                                    onOpenRecipe = { selectedRecipeId = it.id },
                                    onCreateRecipe = {
                                        editingRecipe = null
                                        showEditor = true
                                    },
                                    onEditRecipe = {
                                        editingRecipe = it
                                        showEditor = true
                                    },
                                    onDeleteRecipe = { viewModel.deleteRecipe(it.id) },
                                    onToggleLike = viewModel::toggleLike
                                )

                                MutfakTab.WHEEL -> WheelScreen(
                                    recipes = rankedRecipes,
                                    onOpenRecipe = { selectedRecipeId = it.id },
                                    onAddMissingToShopping = viewModel::addMissingIngredientsToShopping
                                )

                                MutfakTab.DISCOVER -> DiscoverScreen(
                                    rankedRecipes = rankedRecipes,
                                    trendingRecipeId = trendingRecipeId,
                                    gamification = gamification,
                                    weeklyLeaderboard = weeklyLeaderboard,
                                    monthlyLeaderboard = monthlyLeaderboard,
                                    recentCooks = allVisibleCooks,
                                    onOpenRecipe = { selectedRecipeId = it.id },
                                    onOpenUserProfile = { uid, name -> viewingUserProfile = uid to name }
                                )

                                MutfakTab.SHOPPING -> ShoppingScreen(
                                    shopping = shopping,
                                    autoSuggestions = autoSuggestions,
                                    onAddShoppingItem = viewModel::addShoppingItem,
                                    onToggleDone = viewModel::toggleShoppingDone,
                                    onDeleteItem = viewModel::deleteShoppingItem,
                                    onMoveCheckedToPantry = viewModel::moveCheckedToPantry
                                )

                                MutfakTab.SETTINGS -> SettingsScreen(
                                    userEmail = viewModel.user.email,
                                    userProfile = userProfile,
                                    userSettings = userSettings,
                                    analytics = analytics,
                                    isModerator = isModerator,
                                    pendingCooks = allVisibleCooks.filter { it.verification == "bekliyor" },
                                    openReports = reports.filter { it.status == "acik" },
                                    onUpdateDisplayName = viewModel::updateDisplayName,
                                    onToggleShowImages = viewModel::toggleShowImages,
                                    onClearImageCache = viewModel::clearImageCaches,
                                    onModerateCook = viewModel::moderateCook,
                                    onResolveReport = viewModel::resolveReport,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedRecipe != null) {
        val rec = selectedRecipe
        RecipeDetailSheet(
            recipe = rec,
            currentUserId = viewModel.uid,
            isModerator = isModerator,
            isLiked = rec.id in myLikes,
            myRating = myRatings[rec.id],
            comments = activeComments,
            recipeCooks = allVisibleCooks.filter { it.recipeId == rec.id },
            showImages = userSettings.showImages,
            wikiImage = wikimediaImages["rec_${rec.id}"],
            aiImageBase64 = aiGeneratedImages[rec.id],
            isGeneratingAiImage = generatingAiId == rec.id,
            cookVerifyState = cookVerifyState,
            onDismiss = { selectedRecipeId = null },
            onCycleImage = { viewModel.cycleWikimediaImage("rec_${rec.id}", rec.wikimediaQuery) },
            onGenerateAiImage = { viewModel.generateAiRecipePhoto(rec) },
            onToggleLike = { viewModel.toggleLike(rec) },
            onRate = { stars -> viewModel.rateRecipe(rec, stars) },
            onMarkCookedOnly = { viewModel.markRecipeCookedOnly(rec) },
            onAddMissingToShopping = viewModel::addMissingIngredientsToShopping,
            onAddComment = { text -> viewModel.addComment(rec, text) },
            onDeleteComment = { commentId -> viewModel.deleteComment(rec, commentId) },
            onReport = { tType, tId, pId, reason -> viewModel.submitReport(tType, tId, pId, reason) },
            onVerifyCookPhoto = { bmp -> viewModel.verifyCookPhotoWithAi(rec, bmp) },
            onResetCookVerify = viewModel::resetCookVerification,
            onSubmitCookLog = { note, bmp, deduct, onDone ->
                viewModel.submitCookLog(rec, note, bmp, deduct, onDone)
            },
            onEditRecipe = {
                editingRecipe = rec
                selectedRecipeId = null
                showEditor = true
            },
            onDeleteRecipe = {
                viewModel.deleteRecipe(rec.id) { selectedRecipeId = null }
            },
            onOpenUserProfile = { uid, name -> viewingUserProfile = uid to name }
        )
    }

    if (showEditor) {
        RecipeEditorSheet(
            editingRecipe = editingRecipe,
            onDismiss = {
                showEditor = false
                editingRecipe = null
            },
            onSave = { existingId, name, icon, desc, minutes, servings, vis, tags, ings, steps, photo ->
                viewModel.saveRecipe(
                    existingId = existingId,
                    name = name,
                    icon = icon,
                    description = desc,
                    minutes = minutes,
                    servings = servings,
                    visibility = vis,
                    tags = tags,
                    ingredients = ings,
                    steps = steps,
                    photoBase64 = photo
                ) {
                    showEditor = false
                    editingRecipe = null
                }
            }
        )
    }

    if (viewingUserProfile != null) {
        val (targetUid, targetName) = viewingUserProfile!!
        UserProfileDialog(
            userId = targetUid,
            displayName = targetName,
            allRecipes = allCommunityRecipes,
            allCooks = allVisibleCooks,
            onDismiss = { viewingUserProfile = null }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: MutfakTab,
    selected: Boolean,
    openShopCount: Int,
    pendingModCount: Int
) {
    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
    val badgeNum = when (tab) {
        MutfakTab.SHOPPING -> openShopCount
        MutfakTab.SETTINGS -> pendingModCount
        else -> 0
    }
    if (badgeNum > 0) {
        BadgedBox(
            badge = {
                Badge { Text(if (badgeNum > 99) "99+" else badgeNum.toString()) }
            }
        ) {
            Icon(iconVec, contentDescription = tab.label)
        }
    } else {
        Icon(iconVec, contentDescription = tab.label)
    }
}
