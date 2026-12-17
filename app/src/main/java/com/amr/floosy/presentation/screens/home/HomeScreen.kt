package com.amr.floosy.presentation.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.R
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.presentation.components.CardDeck
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageBackground
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.BadgeViewModel
import com.amr.floosy.presentation.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    badgeViewModel: BadgeViewModel = hiltViewModel()
) {
    val tiles by viewModel.tiles.collectAsStateWithLifecycle()
    val badge by badgeViewModel.badge.collectAsStateWithLifecycle()
    val bankBadges by badgeViewModel.bankBadges.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { badgeViewModel.refresh() }
    val bankCards by viewModel.bankCards.collectAsStateWithLifecycle()
    val visaCards by viewModel.visaCards.collectAsStateWithLifecycle()

    val pageColor = rememberPageColor(PageColors.HOME)
    val pageBg = rememberPageBackground(PageColors.HOME)

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val uiPrefs = remember(context) {
        context.getSharedPreferences("floosy_ui", android.content.Context.MODE_PRIVATE)
    }
    var isList by remember { mutableStateOf(uiPrefs.getBoolean("cards_list", false)) }
    val haptic = LocalHapticFeedback.current
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "2.0.0"
    }

    var heroIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newType by remember { mutableIntStateOf(HomeViewModel.TYPE_BANK) }
    var newIcon by remember { mutableStateOf("") }

    // وضع التعديل: إظهار الحذف والتحريك وتعديل الاسم/الأيقونة.
    var editMode by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<HomeTile?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editIcon by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<HomeTile?>(null) }
    // قائمة الضغط المطول (TileDrag) ووضع «اختر ثم اختر» للتبديل (TileMove).
    var longPressTile by remember { mutableStateOf<HomeTile?>(null) }
    var movingTile by remember { mutableStateOf<HomeTile?>(null) }
    var sectionY by remember { mutableFloatStateOf(0f) }
    val badgeScale = remember { Animatable(1f) }

    // نبضة واحدة عند ظهور شارة الريكوست (نظير UiAnim.pulse القديمة).
    LaunchedEffect(badge) {
        if (badge > 0) {
            badgeScale.snapTo(0.55f)
            badgeScale.animateTo(
                1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            )
        }
    }

    // زر الرجوع يلغي وضع التحريك بدل الخروج (نظير TileMove.cancel).
    BackHandler(enabled = movingTile != null) { movingTile = null }

    val heroCards = remember(bankCards, visaCards) { buildHeroCards(bankCards, visaCards) }
    val safeIndex = if (heroCards.isEmpty()) 0 else heroIndex.coerceIn(0, heroCards.lastIndex)

    fun handleTileClick(tile: HomeTile) {
        val moving = movingTile
        if (moving != null && !editMode) {
            movingTile = null
            if (moving.id != tile.id) {
                val fromIdx = tiles.indexOfFirst { it.id == moving.id }
                val toIdx = tiles.indexOfFirst { it.id == tile.id }
                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                    val delta = if (toIdx > fromIdx) 1 else -1
                    val steps = abs(toIdx - fromIdx)
                    scope.launch {
                        repeat(steps) {
                            viewModel.move(moving, delta)
                            delay(140)
                        }
                    }
                }
            }
        } else if (editMode) {
            editingTile = tile
            editTitle = tile.title
            editIcon = tile.iconPath
        } else {
            val route = routeForTile(tile)
            if (route != null) {
                onNavigate(route)
            } else {
                scope.launch { snackbarHostState.showSnackbar("قريبًا") }
            }
        }
    }

    Scaffold(
        containerColor = pageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor)
                ),
                title = { Text("فلوسي فين", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = {
                        editMode = !editMode
                        editingTile = null
                        deleteCandidate = null
                    }) {
                        Text(
                            text = if (editMode) "تم" else "تعديل",
                            color = pageOnColor(pageColor),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            val target = sectionY.toInt()
                                .coerceIn(0, scrollState.maxValue)
                            scrollState.animateScrollTo(target)
                        }
                    }) {
                        Icon(Icons.Filled.GridView, contentDescription = "الأقسام")
                    }
                    IconButton(onClick = {
                        isList = !isList
                        uiPrefs.edit().putBoolean("cards_list", isList).apply()
                    }) {
                        Icon(
                            if (isList) Icons.Filled.GridView else Icons.Filled.ViewAgenda,
                            contentDescription = if (isList) "عرض شبكة" else "عرض قايمة"
                        )
                    }
                    IconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Filled.Settings, contentDescription = "الإعدادات")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // كارت البطل: معرض الكروت القابل للسحب (CardDeck) أو دعوة لإضافة كارت.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (heroCards.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onNavigate("card_editor/null") }
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "إضافة كارت",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "اضغط لإضافة الكارت",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CardDeck(
                            count = heroCards.size,
                            index = safeIndex,
                            modifier = Modifier.fillMaxSize(),
                            onIndexChanged = { heroIndex = it }
                        ) { i ->
                            val hero = heroCards.getOrNull(i)
                            if (hero != null) {
                                HeroCardFace(
                                    hero = hero,
                                    onClick = { onNavigate("bank_cards") }
                                )
                            }
                        }
                        if (heroCards.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                heroCards.indices.forEach { i ->
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(if (i == safeIndex) 10.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (i == safeIndex) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                                            )
                                            .clickable { heroIndex = i }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // سطر الأقسام
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { sectionY = it.positionInParent().y }
                    .padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "الأقسام",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (editMode) "وضع التعديل" else "تقرير الشهر",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (editMode) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (editMode) {
                Text(
                    "اضغط على البلاطة لتعديل اسمها وأيقونتها، أو استخدم الأسهم للترتيب.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (movingTile != null) {
                Text(
                    "اختر البلاطة اللي عايز تبدّلها مع «${movingTile?.title.orEmpty()}» — اضغط عليها تاني للإلغاء.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // شبكة الأقسام ٣ أعمدة
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tiles.isEmpty()) {
                        Text(
                            "لا توجد أقسام",
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (isList) {
                        tiles.forEach { tile ->
                            val tileIndex = tiles.indexOfFirst { it.id == tile.id }
                            val container = when (tile.type) {
                                HomeViewModel.TYPE_REQUEST -> MaterialTheme.colorScheme.tertiaryContainer
                                HomeViewModel.TYPE_BANK -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                            val sub = subtitleFor(tile)
                            val tileBadge = when (tile.type) {
                                HomeViewModel.TYPE_REQUEST -> badge
                                HomeViewModel.TYPE_BANK ->
                                    if (tile.refId.isNotBlank()) bankBadges[tile.refId] ?: 0 else 0
                                else -> 0
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(container)
                                    .then(
                                        if (movingTile?.id == tile.id) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    )
                                    .combinedClickable(
                                        onClick = { handleTileClick(tile) },
                                        onLongClick = {
                                            if (!editMode) {
                                                haptic.performHapticFeedback(
                                                    HapticFeedbackType.LongPress
                                                )
                                                longPressTile = tile
                                            }
                                        },
                                        onLongClickLabel = "خيارات"
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = iconForTile(tile)),
                                    contentDescription = tile.title,
                                    modifier = Modifier.size(30.dp),
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (TileIcons.resFor(tile.iconPath) != 0) {
                                        ColorFilter.tint(MaterialTheme.colorScheme.primary)
                                    } else null
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!editMode && tileBadge > 0) {
                                    Text(
                                        text = if (tileBadge > 99) "99+" else tileBadge.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (editMode) {
                                    if (tileIndex > 0) {
                                        MoveChip(
                                            enabled = true,
                                            icon = Icons.Filled.KeyboardArrowRight,
                                            description = "تحريك لليمين",
                                            onClick = { viewModel.move(tile, -1) }
                                        )
                                    }
                                    if (tileIndex in 0 until tiles.lastIndex) {
                                        MoveChip(
                                            enabled = true,
                                            icon = Icons.Filled.KeyboardArrowLeft,
                                            description = "تحريك لليسار",
                                            onClick = { viewModel.move(tile, 1) }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingTile = tile
                                            editTitle = tile.title
                                            editIcon = tile.iconPath
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "تعديل",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (!tile.locked) {
                                        IconButton(
                                            onClick = { deleteCandidate = tile },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "حذف",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        tiles.chunked(3).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTiles.forEach { tile ->
                                    val tileIndex = tiles.indexOfFirst { it.id == tile.id }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box {
                                            HomeTileCard(
                                                tile = tile,
                                                modifier = Modifier.fillMaxWidth(),
                                                highlighted = movingTile?.id == tile.id,
                                                onLongClick = {
                                                    if (!editMode) {
                                                        haptic.performHapticFeedback(
                                                            HapticFeedbackType.LongPress
                                                        )
                                                        longPressTile = tile
                                                    }
                                                },
                                                onClick = {
                                                    val moving = movingTile
                                                    if (moving != null && !editMode) {
                                                        // وضع الاختيار للتبديل: الضغط على نفس
                                                        // البلاطة يلغي، وعلى بلاطة أخرى يبدّل.
                                                        movingTile = null
                                                        if (moving.id != tile.id) {
                                                            val fromIdx = tiles.indexOfFirst {
                                                                it.id == moving.id
                                                            }
                                                            val toIdx = tiles.indexOfFirst {
                                                                it.id == tile.id
                                                            }
                                                            if (fromIdx >= 0 && toIdx >= 0 &&
                                                                fromIdx != toIdx
                                                            ) {
                                                                val delta =
                                                                    if (toIdx > fromIdx) 1 else -1
                                                                val steps = abs(toIdx - fromIdx)
                                                                scope.launch {
                                                                    // التبديل خطوة-خطوة بتبديل
                                                                    // الجارة عبر HomeViewModel.move
                                                                    // (لا يوجد دالة swap في الـVM).
                                                                    repeat(steps) {
                                                                        viewModel.move(moving, delta)
                                                                        delay(140)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } else if (editMode) {
                                                        editingTile = tile
                                                        editTitle = tile.title
                                                        editIcon = tile.iconPath
                                                    } else {
                                                        val route = routeForTile(tile)
                                                        if (route != null) {
                                                            onNavigate(route)
                                                        } else {
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar("قريبًا")
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                            val tileBadge = when (tile.type) {
                                                HomeViewModel.TYPE_REQUEST -> badge
                                                HomeViewModel.TYPE_BANK ->
                                                    if (tile.refId.isNotBlank())
                                                        bankBadges[tile.refId] ?: 0
                                                    else 0
                                                else -> 0
                                            }
                                            if (!editMode && tileBadge > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(20.dp)
                                                        .graphicsLayer {
                                                            scaleX = badgeScale.value
                                                            scaleY = badgeScale.value
                                                        }
                                                        .semantics {
                                                            contentDescription =
                                                                "رسائل جديدة " +
                                                                    (if (tileBadge > 99) "99+" else tileBadge.toString())
                                                        }
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (tileBadge > 99) "99+" else tileBadge.toString(),
                                                        color = MaterialTheme.colorScheme.onError,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            if (editMode) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(4.dp)
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surface)
                                                        .clickable {
                                                            editingTile = tile
                                                            editTitle = tile.title
                                                            editIcon = tile.iconPath
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Edit,
                                                        contentDescription = "تعديل",
                                                        modifier = Modifier.size(13.dp),
                                                        tint = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                if (!tile.locked) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.errorContainer)
                                                            .clickable { deleteCandidate = tile },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Close,
                                                            contentDescription = "حذف",
                                                            modifier = Modifier.size(13.dp),
                                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (editMode) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MoveChip(
                                                    enabled = tileIndex > 0,
                                                    icon = Icons.Filled.KeyboardArrowRight,
                                                    description = "تحريك لليمين",
                                                    onClick = { viewModel.move(tile, -1) }
                                                )
                                                MoveChip(
                                                    enabled = tileIndex in 0 until tiles.lastIndex,
                                                    icon = Icons.Filled.KeyboardArrowLeft,
                                                    description = "تحريك لليسار",
                                                    onClick = { viewModel.move(tile, 1) }
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(3 - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // زر إضافة خدمة
            OutlinedButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إضافة خدمة")
            }

            Text(
                "AmrAdel@2026 · V$appVersion",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // قائمة فئات الإضافة في Bottom Sheet (نظير AddServiceSheet القديمة):
    // البنوك مفعّلة، والبقية تظهر بشارة «قريبًا» بلا مستمع.
    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "إضافة خدمة",
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                AddServiceRow(
                    iconRes = R.drawable.ic_new_card,
                    fallbackEmoji = "🏦",
                    label = "بنوك",
                    usable = true,
                    onClick = {
                        showAddSheet = false
                        newType = HomeViewModel.TYPE_BANK
                        showAddDialog = true
                    }
                )
                AddServiceRow(
                    iconRes = R.drawable.ic_new_we,
                    fallbackEmoji = "📱",
                    label = "محمول وإنترنت",
                    usable = false,
                    onClick = {}
                )
                AddServiceRow(
                    iconRes = 0,
                    fallbackEmoji = "💧",
                    label = "شركات ميا",
                    usable = false,
                    onClick = {}
                )
                AddServiceRow(
                    iconRes = 0,
                    fallbackEmoji = "🔥",
                    label = "شركات غاز",
                    usable = false,
                    onClick = {}
                )
                AddServiceRow(
                    iconRes = R.drawable.ic_new_add,
                    fallbackEmoji = "➕",
                    label = "أخرى",
                    usable = false,
                    onClick = {}
                )
            }
        }
    }

    // قائمة الضغط المطول على البلاطة (نظير TileDrag): تحريك أو حذف.
    val pressed = longPressTile
    if (pressed != null) {
        AlertDialog(
            onDismissRequest = { longPressTile = null },
            title = { Text(pressed.title) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            longPressTile = null
                            movingTile = pressed
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "دوس على البلاطة اللي عايز تبدلها"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تحريك") }
                    TextButton(
                        onClick = {
                            longPressTile = null
                            // الحذف من هنا للبنوك فقط (نظير TileDelete.run).
                            if (pressed.type == HomeViewModel.TYPE_BANK) {
                                deleteCandidate = pressed
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "العنصر ده مش قابل للحذف من هنا"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حذف") }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressTile = null }) { Text("إلغاء") }
            }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة خدمة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("اسم الخدمة") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_BANK,
                            onClick = { newType = HomeViewModel.TYPE_BANK },
                            label = { Text("بنك") }
                        )
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_REQUEST,
                            onClick = { newType = HomeViewModel.TYPE_REQUEST },
                            label = { Text("ريكوست") }
                        )
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_PHONE,
                            onClick = { newType = HomeViewModel.TYPE_PHONE },
                            label = { Text("اتصالات") }
                        )
                    }
                    if (newType == HomeViewModel.TYPE_BANK) {
                        Text(
                            "البنك الجديد يُنشئ حساب Debit ويفتح شاشته الخاصة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "الأيقونة (اختياري)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconPickerRow(
                        selected = newIcon,
                        onSelect = { newIcon = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val createdRef = viewModel.addTile(newTitle, newType, iconPath = newIcon)
                    newTitle = ""
                    newIcon = ""
                    showAddDialog = false
                    // البنك الجديد يُنشئ بلاطة بمعرّف refId — نفتح شاشة القالب فورًا.
                    if (newType == HomeViewModel.TYPE_BANK && createdRef.isNotBlank()) {
                        onNavigate("bank_template/$createdRef")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // حوار تعديل الاسم والأيقونة
    val editing = editingTile
    if (editing != null) {
        AlertDialog(
            onDismissRequest = { editingTile = null },
            title = { Text("تعديل الخدمة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("اسم الخدمة") },
                        singleLine = true
                    )
                    Text(
                        "الأيقونة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconPickerRow(
                        selected = editIcon,
                        onSelect = { editIcon = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editTitle.isNotBlank()) {
                        viewModel.rename(editing, editTitle)
                        if (editIcon != editing.iconPath) viewModel.setIcon(editing, editIcon)
                    }
                    editingTile = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingTile = null }) { Text("إلغاء") }
            }
        )
    }

    // حوار تأكيد الحذف
    val deleting = deleteCandidate
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف الخدمة") },
            text = {
                Text(
                    if (deleting.type == HomeViewModel.TYPE_BANK) {
                        "هتحذف البنك «${deleting.title}» وكل بياناته نهائيًا. متأكد؟"
                    } else {
                        "هتحذف «${deleting.title}» نهائيًا. متأكد؟"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(deleting)
                    deleteCandidate = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("إلغاء") }
            }
        )
    }
}

/** وجه كارت البطل داخل CardDeck (كان جزءًا من كارت البطل القديم). */
@Composable
private fun HeroCardFace(
    hero: HeroCard,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Text(
            "مرحباً بك",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hero.name.ifBlank { "كارت البنك" },
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = hero.bank,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = hero.balance,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = hero.line3,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeTileCard(
    tile: HomeTile,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val container = when (tile.type) {
        HomeViewModel.TYPE_REQUEST -> MaterialTheme.colorScheme.tertiaryContainer
        HomeViewModel.TYPE_BANK -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val sub = subtitleFor(tile)
    Box(
        modifier = modifier
            .height(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .then(
                if (highlighted) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "خيارات"
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(id = iconForTile(tile)),
                contentDescription = tile.title,
                modifier = Modifier
                    .height(34.dp)
                    .widthIn(max = 56.dp),
                contentScale = ContentScale.Fit,
                // أيقونات ic_new_* البيضاء تُلوَّن بلون الثيم وقت العرض.
                colorFilter = if (TileIcons.resFor(tile.iconPath) != 0) {
                    ColorFilter.tint(MaterialTheme.colorScheme.primary)
                } else {
                    null
                }
            )
            Text(
                text = tile.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** صف فئة في شيت الإضافة؛ غير المفعّل يظهر بشارة «قريبًا» فقط (نظير AddServiceSheet.row). */
@Composable
private fun AddServiceRow(
    iconRes: Int,
    fallbackEmoji: String,
    label: String,
    usable: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = usable, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (iconRes != 0) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
            )
        } else {
            Text(text = fallbackEmoji, style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (usable) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!usable) {
            Text(
                text = "قريبًا",
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoveChip(
    enabled: Boolean,
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (enabled) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(18.dp),
            tint = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun IconPickerRow(
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconChoice(
            key = "",
            selected = selected.isEmpty(),
            onClick = { onSelect("") }
        )
        TileIcons.KEYS.forEach { key ->
            IconChoice(
                key = key,
                selected = selected == key,
                onClick = { onSelect(key) }
            )
        }
    }
}

@Composable
private fun IconChoice(
    key: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val res = TileIcons.resFor(key)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (res != 0) {
            Image(
                painter = painterResource(id = res),
                contentDescription = TileIcons.labelFor(key),
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
            )
        } else {
            Text(
                text = "افتراضي",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun iconForTile(tile: HomeTile): Int {
    val custom = TileIcons.resFor(tile.iconPath)
    if (custom != 0) return custom
    return when (tile.id) {
        "fix_alahli" -> R.drawable.icon_bank_alahli
        "fix_central" -> R.drawable.icon_central_bank
        "fix_we" -> R.drawable.icon_we
        "fix_etisalat" -> R.drawable.icon_etisalat
        "fix_vodafone" -> R.drawable.icon_vodafone
        "fix_request" -> R.drawable.icon_request
        else -> when (tile.type) {
            HomeViewModel.TYPE_REQUEST -> R.drawable.icon_request
            HomeViewModel.TYPE_PHONE -> R.drawable.icon_we
            else -> R.drawable.icon_bank_united
        }
    }
}

private fun subtitleFor(tile: HomeTile): String {
    val sub = when {
        tile.locked -> "ثابت"
        tile.type == HomeViewModel.TYPE_BANK -> "حساب"
        tile.type == HomeViewModel.TYPE_REQUEST -> "طلبات"
        tile.type == HomeViewModel.TYPE_PHONE -> "اتصالات"
        else -> ""
    }
    return if (tile.title.trim().equals(sub.trim(), ignoreCase = true)) "" else sub
}

private fun routeForTile(tile: HomeTile): String? = when (tile.id) {
    "fix_alahli" -> "bank_ahli"
    "fix_central" -> "central"
    "fix_request" -> "requests"
    // شاشة الأيقونة لكل مزوّد اتصالات (نظير IconPageActivity القديمة).
    "fix_we" -> "icon_page/ic_new_we"
    "fix_etisalat" -> "icon_page/ic_new_etisalat"
    "fix_vodafone" -> "icon_page/ic_new_vodafone"
    else -> when (tile.type) {
        HomeViewModel.TYPE_REQUEST -> "requests"
        // بنك مخصص بمعرّف مرجعي يفتح شاشة قالب البنك؛ البلاطة القديمة بلا مرجع تظل على الكروت.
        HomeViewModel.TYPE_BANK ->
            if (tile.refId.isNotBlank()) "bank_template/${tile.refId}" else "bank_cards"
        HomeViewModel.TYPE_PHONE ->
            if (TileIcons.resFor(tile.iconPath) != 0) {
                "icon_page/${tile.iconPath.trim()}"
            } else {
                "icon_page/ic_new_we"
            }
        else -> null
    }
}

private data class HeroCard(
    val id: String,
    val name: String,
    val bank: String,
    val balance: String,
    val line3: String
)

private fun buildHeroCards(bankCards: List<BankCard>, visaCards: List<VisaCard>): List<HeroCard> {
    val fmt = DecimalFormat("#,##0.##")
    return bankCards.map { c ->
        HeroCard(
            id = c.id,
            name = c.name,
            bank = c.accountType,
            balance = fmt.format(c.balance),
            line3 = "رقم الحساب: ****" + c.accountNo.takeLast(4)
        )
    } + visaCards.map { c ->
        HeroCard(
            id = c.id,
            name = c.name,
            bank = "فيزا",
            balance = fmt.format(c.balance),
            line3 = "رقم الحساب: ****" + c.accountNo.takeLast(4)
        )
    }
}
