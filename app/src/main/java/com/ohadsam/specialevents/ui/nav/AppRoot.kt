package com.ohadsam.specialevents.ui.nav

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import com.ohadsam.specialevents.ui.family.FamilyScreen
import com.ohadsam.specialevents.ui.family.FamilyViewModel
import com.ohadsam.specialevents.ui.family.TiesViewModel
import com.ohadsam.specialevents.ui.people.PeopleScreen
import com.ohadsam.specialevents.ui.people.PeopleViewModel
import com.ohadsam.specialevents.ui.people.PersonScreen
import com.ohadsam.specialevents.ui.people.PersonViewModel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.ohadsam.specialevents.update.Updater
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.contacts.PhotoStore
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ohadsam.specialevents.AppContainer
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ohadsam.specialevents.ui.backup.BackupScreen
import com.ohadsam.specialevents.ui.backup.BackupViewModel
import com.ohadsam.specialevents.ui.calendar.CalendarScreen
import com.ohadsam.specialevents.ui.calsync.CalendarSyncScreen
import com.ohadsam.specialevents.ui.calsync.CalendarSyncViewModel
import com.ohadsam.specialevents.ui.checklist.ChecklistScreen
import com.ohadsam.specialevents.ui.checklist.ChecklistViewModel
import com.ohadsam.specialevents.ui.common.ViewModelFactory
import com.ohadsam.specialevents.ui.upcoming.UpcomingScreen
import com.ohadsam.specialevents.ui.contacts.ImportContactsScreen
import com.ohadsam.specialevents.ui.contacts.ImportContactsViewModel
import com.ohadsam.specialevents.ui.detail.DetailScreen
import com.ohadsam.specialevents.ui.greetings.GreetingScreen
import com.ohadsam.specialevents.ui.greetings.GreetingViewModel
import com.ohadsam.specialevents.ui.greetings.TemplatesScreen
import com.ohadsam.specialevents.ui.detail.DetailViewModel
import com.ohadsam.specialevents.ui.editor.EditorScreen
import com.ohadsam.specialevents.ui.help.GuideScreen
import com.ohadsam.specialevents.ui.help.HelpTopic
import com.ohadsam.specialevents.ui.help.LocalOpenGuide
import com.ohadsam.specialevents.ui.groups.GroupEditorScreen
import com.ohadsam.specialevents.ui.groups.GroupEditorViewModel
import com.ohadsam.specialevents.ui.groups.GroupsScreen
import com.ohadsam.specialevents.ui.groups.GroupsViewModel
import com.ohadsam.specialevents.ui.editor.EditorViewModel
import com.ohadsam.specialevents.ui.print.PrintScreen
import com.ohadsam.specialevents.ui.print.PrintViewModel
import com.ohadsam.specialevents.ui.reminders.EventRemindersScreen
import com.ohadsam.specialevents.ui.reminders.EventRemindersViewModel
import com.ohadsam.specialevents.ui.review.YearReviewScreen
import com.ohadsam.specialevents.ui.review.YearReviewViewModel
import com.ohadsam.specialevents.ui.search.SearchScreen
import com.ohadsam.specialevents.ui.share.ShareScreen
import com.ohadsam.specialevents.ui.share.ShareViewModel
import com.ohadsam.specialevents.ui.settings.ReminderHealthScreen
import com.ohadsam.specialevents.ui.settings.LogsScreen
import com.ohadsam.specialevents.ui.settings.OnboardingDialog
import com.ohadsam.specialevents.ui.settings.SettingsScreen

@Composable
fun AppRoot(container: AppContainer, pendingRoute: String? = null, onRouteHandled: () -> Unit = {}) {
    val nav = rememberNavController()
    val openGuide: (HelpTopic) -> Unit = { nav.navigate(Routes.guide(it.key)) { launchSingleTop = true } }
    CompositionLocalProvider(LocalOpenGuide provides openGuide) { AppScaffold(container, nav, pendingRoute, onRouteHandled) }
}

/** Screens the general search can open directly (the `route:` targets of its entries). */
private fun searchRoute(key: String): String? = when (key) {
    "groups" -> Routes.GROUPS
    "templates" -> Routes.TEMPLATES
    "print" -> Routes.print()
    "backup" -> Routes.backup()
    "calendar_sync" -> Routes.CALENDAR_SYNC
    "year_review" -> Routes.YEAR_REVIEW
    "reminder_health" -> Routes.REMINDER_HEALTH
    "import_contacts" -> Routes.IMPORT_CONTACTS
    "logs" -> Routes.LOGS
    "family" -> Routes.family()
    "people" -> Routes.PEOPLE
    "guide" -> Routes.guide()
    else -> null
}

@Composable
private fun AppScaffold(container: AppContainer, nav: NavHostController, pendingRoute: String?, onRouteHandled: () -> Unit) {
    val factory = remember { ViewModelFactory(container) }
    LaunchedEffect(pendingRoute) {
        pendingRoute?.let {
            // A route that does not exist (an old notification, a foreign intent) is dropped instead of crashing.
            runCatching { nav.navigate(it) { launchSingleTop = true } }
            onRouteHandled()
        }
    }
    val settings by container.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val finishOnboarding = { scope.launch { container.settings.update { it.copy(onboardingDone = true) } }; Unit }
    if (settings?.onboardingDone == false) {
        OnboardingDialog(
            onOpenGuide = {
                finishOnboarding()
                nav.navigate(Routes.guide(HelpTopic.START.key)) { launchSingleTop = true }
            },
            onDismiss = { finishOnboarding() },
        )
    }
    val snackbar = remember { SnackbarHostState() }
    val appContext = LocalContext.current
    // Once a day at most, and only while the user keeps the automatic check on: ask the release page whether a newer build exists.
    var updatePrompt by remember { mutableStateOf<com.ohadsam.specialevents.update.RemoteVersion?>(null) }
    val autoCheck = settings?.autoUpdateCheck == true
    LaunchedEffect(autoCheck) {
        val s = settings ?: return@LaunchedEffect
        if (!autoCheck || System.currentTimeMillis() - s.lastUpdateCheckAt < UPDATE_CHECK_INTERVAL_MS) return@LaunchedEffect
        val result = withContext(Dispatchers.IO) { Updater.check(appContext) }
        container.settings.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }
        if (result is Updater.Check.Available && result.remote.versionName != s.dismissedUpdateVersion) updatePrompt = result.remote
    }
    updatePrompt?.let { remote ->
        AlertDialog(
            onDismissRequest = { updatePrompt = null },
            title = { Text(stringResource(R.string.update_prompt_title)) },
            text = { Text(stringResource(R.string.update_prompt_body, remote.versionName, runCatching { Updater.installedName(appContext) }.getOrDefault(""))) },
            confirmButton = {
                TextButton(onClick = {
                    updatePrompt = null
                    container.settingsSection.value = "updates"
                    nav.navigate(TopLevel.SETTINGS.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }) { Text(stringResource(R.string.update_prompt_now)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    updatePrompt = null
                    scope.launch { container.settings.update { it.copy(dismissedUpdateVersion = remote.versionName) } }
                }) { Text(stringResource(R.string.update_prompt_later)) }
            },
        )
    }
    LaunchedEffect(Unit) {
        container.undoDelete.notices.collect { deleted ->
            val result = snackbar.showSnackbar(
                message = appContext.getString(R.string.event_deleted, deleted.title),
                actionLabel = appContext.getString(R.string.action_undo),
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                runCatching { container.undoDelete.restore(deleted) }.onFailure { container.logger.w("Undo", "restore failed", it) }
            } else {
                PhotoStore.delete(deleted.photoUri)
            }
        }
    }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = TopLevel.entries.any { it.route == currentRoute }

    Scaffold(
        // Insets are handled by the bottom bar and by each screen's own Scaffold; avoid double padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    TopLevel.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                nav.navigate(dest.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = TopLevel.UPCOMING.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(TopLevel.UPCOMING.route) {
                UpcomingScreen(
                    viewModel(factory = factory),
                    onAddEvent = { nav.navigate(Routes.editor(0)) },
                    onOpenEvent = { nav.navigate(Routes.detail(it)) },
                    onOpenSearch = { nav.navigate(Routes.SEARCH) },
                    onOpenReminderHealth = { nav.navigate(Routes.REMINDER_HEALTH) },
                    onImportContacts = { nav.navigate(Routes.IMPORT_CONTACTS) },
                    onOpenCalendar = {
                        nav.navigate(TopLevel.CALENDAR.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(TopLevel.CALENDAR.route) {
                CalendarScreen(
                    viewModel(factory = factory),
                    onOpenEvent = { nav.navigate(Routes.detail(it)) },
                    onAddEvent = { nav.navigate(Routes.editor(0, it)) },
                )
            }
            composable(TopLevel.SETTINGS.route) {
                val requestedSection by container.settingsSection.collectAsState()
                SettingsScreen(
                    viewModel(factory = factory),
                    onOpenLogs = { nav.navigate(Routes.LOGS) },
                    onOpenReminderHealth = { nav.navigate(Routes.REMINDER_HEALTH) },
                    onImportContacts = { nav.navigate(Routes.IMPORT_CONTACTS) },
                    onOpenTemplates = { nav.navigate(Routes.TEMPLATES) },
                    onOpenBackup = { nav.navigate(Routes.backup()) },
                    onOpenCalendarSync = { nav.navigate(Routes.CALENDAR_SYNC) },
                    onOpenReview = { nav.navigate(Routes.YEAR_REVIEW) },
                    onOpenFamily = { nav.navigate(Routes.family()) },
                    onOpenPeople = { nav.navigate(TopLevel.PEOPLE.route) { launchSingleTop = true } },
                    onOpenGroups = { nav.navigate(Routes.GROUPS) },
                    onOpenPrint = { nav.navigate(Routes.print()) },
                    onOpenGuide = { nav.navigate(Routes.guide()) },
                    requestedSection = requestedSection,
                    onSectionShown = { container.settingsSection.value = null },
                )
            }
            composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: DetailViewModel = viewModel(key = "detail-$id", factory = DetailViewModel.Factory(container, id))
                DetailScreen(vm, onBack = { nav.popBackStack() }, onEdit = { nav.navigate(Routes.editor(id)) }, onEditReminders = { nav.navigate(Routes.eventReminders(id)) }, onGreet = { nav.navigate(Routes.greeting(id)) }, onOpenChecklist = { nav.navigate(Routes.checklist(id)) }, onShare = { nav.navigate(Routes.share(listOf(id))) }, onPrintCard = { nav.navigate(Routes.print(id)) }, onOpenFamily = { nav.navigate(Routes.family(id)) }, onOpenPerson = { nav.navigate(Routes.person(it)) }, ties = viewModel(factory = TiesViewModel.Factory(container)))
            }
            composable(
                Routes.EDITOR,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("person") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val date = entry.arguments?.getString("date")?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
                val person = entry.arguments?.getLong("person")?.takeIf { it > 0 }
                val vm: EditorViewModel = viewModel(key = "editor-$id-$date-$person", factory = EditorViewModel.Factory(container, id, date, person))
                EditorScreen(vm, onClose = { nav.popBackStack() }, onSaved = { nav.popBackStack() })
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    viewModel(factory = factory),
                    onBack = { nav.popBackStack() },
                    onOpenEvent = { nav.navigate(Routes.detail(it)) },
                    onOpenTarget = { target ->
                        val key = target.substringAfter(':')
                        when (target.substringBefore(':')) {
                            "guide" -> nav.navigate(Routes.guide(key)) { launchSingleTop = true }
                            "section" -> {
                                container.settingsSection.value = key
                                nav.navigate(TopLevel.SETTINGS.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                            else -> searchRoute(key)?.let { route -> nav.navigate(route) { launchSingleTop = true } }
                        }
                    },
                )
            }
            composable(Routes.EVENT_REMINDERS, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: EventRemindersViewModel = viewModel(key = "reminders-$id", factory = EventRemindersViewModel.Factory(container, id))
                EventRemindersScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.GREETING,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("day") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("rule") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val day = entry.arguments?.getLong("day")?.takeIf { it >= 0 }
                val rule = entry.arguments?.getLong("rule")?.takeIf { it >= 0 }
                val vm: GreetingViewModel = viewModel(key = "greeting-$id-$day-$rule", factory = GreetingViewModel.Factory(container, id, day, rule))
                GreetingScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.CHECKLIST, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: ChecklistViewModel = viewModel(key = "checklist-$id", factory = ChecklistViewModel.Factory(container, id))
                ChecklistScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.BACKUP,
                arguments = listOf(
                    navArgument("uri") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val vm: BackupViewModel = viewModel(factory = BackupViewModel.Factory(container))
                BackupScreen(vm, onBack = { nav.popBackStack() }, openUri = entry.arguments?.getString("uri"), onShareEvents = { nav.navigate(Routes.share()) })
            }
            composable(Routes.YEAR_REVIEW) {
                val vm: YearReviewViewModel = viewModel(factory = YearReviewViewModel.Factory(container))
                YearReviewScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.CALENDAR_SYNC) {
                val vm: CalendarSyncViewModel = viewModel(factory = CalendarSyncViewModel.Factory(container))
                CalendarSyncScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.GUIDE,
                arguments = listOf(
                    navArgument("topic") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                GuideScreen(HelpTopic.byKey(entry.arguments?.getString("topic")), onBack = { nav.popBackStack() })
            }
            composable(
                Routes.SHARE,
                arguments = listOf(
                    navArgument("ids") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val ids = entry.arguments?.getString("ids")?.split(',')?.mapNotNull { it.toLongOrNull() }?.toSet().orEmpty()
                val vm: ShareViewModel = viewModel(key = "share-$ids", factory = ShareViewModel.Factory(container, ids))
                ShareScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.PRINT,
                arguments = listOf(
                    navArgument("event") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("tree") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) { entry ->
                val eventId = entry.arguments?.getLong("event")?.takeIf { it >= 0 }
                val tree = entry.arguments?.getBoolean("tree") == true
                val vm: PrintViewModel = viewModel(key = "print-$eventId-$tree", factory = PrintViewModel.Factory(container, eventId, tree))
                PrintScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.FAMILY,
                arguments = listOf(
                    navArgument("focus") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("add") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) { entry ->
                val focus = entry.arguments?.getLong("focus")?.takeIf { it >= 0 }
                val vm: FamilyViewModel = viewModel(key = "family-$focus", factory = FamilyViewModel.Factory(container, focus))
                FamilyScreen(vm, viewModel(factory = TiesViewModel.Factory(container)), onBack = { nav.popBackStack() }, onOpenEvent = { nav.navigate(Routes.detail(it)) }, onPrint = { nav.navigate(Routes.print(tree = true)) }, startAdding = entry.arguments?.getBoolean("add") == true)
            }
            composable(Routes.PEOPLE) {
                val vm: PeopleViewModel = viewModel(factory = PeopleViewModel.Factory(container))
                PeopleScreen(
                    vm,
                    onOpenFamily = { nav.navigate(Routes.family()) },
                    onOpenPerson = { nav.navigate(Routes.person(it)) },
                    onOpenEvent = { nav.navigate(Routes.detail(it)) },
                    onShareDates = { nav.navigate(Routes.share()) },
                    onImportOther = { nav.navigate(Routes.backup(it.toString())) },
                )
            }
            composable(Routes.PERSON, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: PersonViewModel = viewModel(key = "person-$id", factory = PersonViewModel.Factory(container, id))
                val peopleVm: PeopleViewModel = viewModel(factory = PeopleViewModel.Factory(container))
                PersonScreen(
                    vm,
                    peopleVm,
                    onBack = { nav.popBackStack() },
                    onOpenEvent = { nav.navigate(Routes.detail(it)) },
                    onAddDate = { nav.navigate(Routes.editor(0L, personId = id)) },
                    onShareDates = { nav.navigate(Routes.share(it)) },
                    onOpenTree = { nav.navigate(Routes.family(it)) },
                    ties = viewModel(factory = TiesViewModel.Factory(container)),
                )
            }
            composable(Routes.GROUPS) {
                GroupsScreen(viewModel(factory = GroupsViewModel.Factory(container)), onBack = { nav.popBackStack() }, onOpenGroup = { nav.navigate(Routes.group(it)) })
            }
            composable(Routes.GROUP_EDITOR, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: GroupEditorViewModel = viewModel(key = "group-$id", factory = GroupEditorViewModel.Factory(container, id))
                GroupEditorScreen(vm, onClose = { nav.popBackStack() }, onShare = { ids -> nav.navigate(Routes.share(ids)) })
            }
            composable(Routes.TEMPLATES) {
                TemplatesScreen(viewModel(factory = factory), onBack = { nav.popBackStack() })
            }
            composable(Routes.IMPORT_CONTACTS) {
                val vm: ImportContactsViewModel = viewModel(factory = factory)
                ImportContactsScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.REMINDER_HEALTH) {
                ReminderHealthScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Routes.LOGS) {
                LogsScreen(logger = container.logger, onBack = { nav.popBackStack() })
            }
        }
    }
}

private const val UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
