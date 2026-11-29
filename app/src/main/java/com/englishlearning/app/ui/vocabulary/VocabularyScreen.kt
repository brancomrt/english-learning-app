package com.englishlearning.app.ui.vocabulary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.englishlearning.app.data.database.entity.VocabularyCardEntity
import com.englishlearning.app.domain.gamification.SrsRating
import com.englishlearning.app.ui.components.TtsManager
import com.englishlearning.app.ui.components.TtsState
import com.englishlearning.app.ui.components.expressivePressMotion
import com.englishlearning.app.ui.components.rememberMorphingCornerShape
import com.englishlearning.app.ui.components.rememberTtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    navController: NavController,
    viewModel: VocabularyViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val (ttsManager, ttsState) = rememberTtsManager()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (uiState) {
                            is VocabularyUiState.Reviewing -> "Vocabulário"
                            is VocabularyUiState.Done -> "Sessão concluída"
                            else -> "Vocabulário"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState is VocabularyUiState.Reviewing)
                            viewModel.backToSelection()
                        else
                            navController.popBackStack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is VocabularyUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is VocabularyUiState.Selecting -> {
                    SelectionScreen(
                        state = state,
                        onLevelSelected = viewModel::selectLevel,
                        onCategorySelected = viewModel::selectCategory,
                        onStart = viewModel::startSession
                    )
                }
                is VocabularyUiState.Reviewing -> {
                    ReviewScreen(
                        state = state,
                        ttsManager = ttsManager,
                        ttsState = ttsState,
                        onReveal = viewModel::revealCard,
                        onRate = viewModel::rateCard
                    )
                }
                is VocabularyUiState.Done -> {
                    DoneScreen(
                        state = state,
                        onRestart = viewModel::startSession,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

// ─── Tela de seleção ─────────────────────────────────────────────────────────

@Composable
private fun SelectionScreen(
    state: VocabularyUiState.Selecting,
    onLevelSelected: (Int) -> Unit,
    onCategorySelected: (Int) -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Seletor de nível
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.levels) { level ->
                val name = when (level.nameKey) {
                    "level_beginner" -> "A1"
                    "level_elementary" -> "A2"
                    "level_pre_intermediate" -> "A2+"
                    "level_intermediate" -> "B1"
                    "level_upper_intermediate" -> "B2"
                    "level_advanced" -> "C1"
                    else -> level.nameKey.replace("level_", "")
                }
                FilterChip(
                    selected = level.id == state.selectedLevelId,
                    onClick = { onLevelSelected(level.id) },
                    label = { Text(name, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        // Seletor de categoria
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Chip "Todas" como primeira opção
            item {
                FilterChip(
                    selected = state.selectedCategoryId == VocabularyViewModel.ALL_CATEGORIES_ID,
                    onClick = { onCategorySelected(VocabularyViewModel.ALL_CATEGORIES_ID) },
                    label = { Text("Todas", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    )
                )
            }
            items(state.filteredCategories) { cat ->
                val name = categoryDisplayName(cat.nameKey)
                FilterChip(
                    selected = cat.id == state.selectedCategoryId,
                    onClick = { onCategorySelected(cat.id) },
                    label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        // Info da sessão
        Card(
            modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Sessão de hoje",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBox(label = "Revisar", value = state.dueCount.toString())
                    StatBox(label = "Novos", value = state.newCount.toString())
                    StatBox(
                        label = "Total",
                        value = (state.dueCount + state.newCount.coerceAtMost(20)).toString()
                    )
                }

                val total = state.dueCount + state.newCount.coerceAtMost(20)
                if (total == 0) {
                    Text(
                        "Nenhum card para revisar hoje nesta categoria!",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        val total = state.dueCount + state.newCount.coerceAtMost(20)
        Button(
            onClick = onStart,
            enabled = total > 0,
            modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth()
        ) {
            Text(
                text = if (total > 0) "Iniciar ($total cards)" else "Nada para revisar hoje",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "O algoritmo FSRS agendará a próxima revisão\nautomaticamente com base no seu desempenho.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Tela de revisão ─────────────────────────────────────────────────────────

@Composable
private fun ReviewScreen(
    state: VocabularyUiState.Reviewing,
    ttsManager: TtsManager?,
    ttsState: TtsState,
    onReveal: () -> Unit,
    onRate: (SrsRating) -> Unit
) {
    // TTS automático ao revelar
    LaunchedEffect(state.card.id, state.isRevealed) {
        if (state.isRevealed) {
            kotlinx.coroutines.delay(300)
            ttsManager?.speak(state.card.word)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Barra de progresso com Spring Motion
        val progress = if (state.total > 0) state.reviewed.toFloat() / state.total else 0f
        val animatedProgress by animateFloatAsState(
            targetValue = progress,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "vocab_progress_spring"
        )
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${state.reviewed} / ${state.total}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End)
        )

        Spacer(Modifier.weight(1f))

        // Transição elástica baseada em física de molas (Spring Motion - M3 Expressive)
        AnimatedContent(
            targetState = state.card,
            transitionSpec = {
                (slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(spring(stiffness = Spring.StiffnessMedium))) togetherWith (slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth },
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut(spring(stiffness = Spring.StiffnessMedium)))
            },
            contentKey = { it.id },
            label = "card_deck_transition"
        ) { card ->
            // Cada card tem seu próprio estado de flip
            // Quando o card muda, isRevealed reseta para false no ViewModel,
            // então o novo card sempre começa mostrando a frente
            FlippableCard(
                card = card,
                isRevealed = if (card.id == state.card.id) state.isRevealed else false,
                ttsManager = ttsManager,
                ttsState = ttsState,
                onReveal = onReveal,
                onRate = onRate
            )
        }

        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun FlippableCard(
    card: VocabularyCardEntity,
    isRevealed: Boolean,
    ttsManager: TtsManager?,
    ttsState: TtsState,
    onReveal: () -> Unit,
    onRate: (SrsRating) -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "flip"
    )
    
    // Mostra CardBack APENAS se isRevealed=true E a rotação passou de 90°
    // Isso é CRÍTICO: garante que quando isRevealed=false, SEMPRE mostra CardFront
    val showBack = isRevealed && rotation > 90f

    Box(
        modifier = Modifier
            .width(320.dp)
            .height(440.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
    ) {
        if (!showBack) {
            CardFront(card = card, onReveal = onReveal)
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                CardBack(
                    card = card,
                    ttsManager = ttsManager,
                    ttsState = ttsState,
                    onRate = onRate
                )
            }
        }
    }
}

private data class VocabVisual(
    val gradientColors: List<Color>,
    val icon: ImageVector,
    val emojis: String,
    val label: String
)

private fun resolveVocabVisual(word: String, example: String, categoryId: Int): VocabVisual {
    val text = "$word $example".lowercase()
    fun hasAny(vararg keys: String) = keys.any { text.contains(it) }
    return when {
        hasAny("dog", "cat", "bird", "animal", "horse", "cow", "sheep", "elephant", "mouse", "monkey", "fish", "tree", "flower", "garden", "lion", "tiger") ->
            VocabVisual(listOf(Color(0xFF1B5E20), Color(0xFF43A047)), Icons.Filled.Pets, "🐶 🐱 🌳", "Nature & Animals")
        hasAny("family", "mother", "father", "son", "daughter", "wife", "husband", "friend", "boy", "girl", "child", "baby", "people", "teacher", "student") ->
            VocabVisual(listOf(Color(0xFF0D47A1), Color(0xFF1E88E5)), Icons.Filled.Groups, "👨‍👩‍👧‍👦 🎓 👋", "People & Family")
        hasAny("colour", "color", "black", "white", "red", "green", "blue", "yellow", "purple", "grey", "pink", "brown", "orange") ->
            VocabVisual(listOf(Color(0xFF4A148C), Color(0xFF8E24AA)), Icons.Filled.Palette, "🎨 🌈 🖍️", "Colours & Arts")
        hasAny("shirt", "trousers", "shorts", "jacket", "shoe", "boot", "sock", "hat", "dress", "skirt", "suit", "tie", "coat", "clothes", "wear") ->
            VocabVisual(listOf(Color(0xFF880E4F), Color(0xFFD81B60)), Icons.Filled.Checkroom, "👗 👔 👟", "Clothes & Style")
        hasAny("plus", "minus", "number", "count", "hundred", "million", "first", "second", "third", "money", "price", "cost", "pay") ->
            VocabVisual(listOf(Color(0xFF283593), Color(0xFF3949AB)), Icons.Filled.Calculate, "🔢 💳 📊", "Numbers & Value")
        hasAny("head", "face", "hand", "eye", "ear", "mouth", "nose", "hair", "body", "heart", "doctor", "nurse", "hospital", "health", "medicine") ->
            VocabVisual(listOf(Color(0xFFB71C1C), Color(0xFFE53935)), Icons.Filled.Favorite, "❤️ 🩺 🖐️", "Body & Health")
        hasAny("server", "code", "deploy", "database", "cloud", "network", "bug", "api", "software", "hardware", "computer", "screen", "keyboard", "git") ->
            VocabVisual(listOf(Color(0xFF0F172A), Color(0xFF2563EB)), Icons.Filled.Computer, "💻 ☁️ ⚙️", "Tech & Computing")
        hasAny("country", "world", "city", "travel", "airport", "flight", "hotel", "train", "bus", "car", "plane", "brazil", "england", "sea", "mountain") ->
            VocabVisual(listOf(Color(0xFF004D40), Color(0xFF00897B)), Icons.Filled.Public, "🌍 ✈️ 🗺️", "World & Travel")
        hasAny("food", "eat", "drink", "cake", "sugar", "sweet", "bread", "milk", "water", "coffee", "tea", "apple", "fruit", "breakfast", "lunch", "dinner", "cook") ->
            VocabVisual(listOf(Color(0xFFE65100), Color(0xFFFB8C00)), Icons.Filled.Restaurant, "🍎 ☕ 🎂", "Food & Drinks")
        hasAny("rain", "wind", "snow", "sun", "weather", "winter", "summer", "spring", "autumn", "morning", "evening", "week", "month", "year") ->
            VocabVisual(listOf(Color(0xFF01579B), Color(0xFF039BE5)), Icons.Filled.WbSunny, "☀️ 🌧️ 📅", "Time & Weather")
        hasAny("football", "tennis", "sport", "swim", "music", "guitar", "piano", "game", "play", "toy", "ball") ->
            VocabVisual(listOf(Color(0xFF33691E), Color(0xFF7CB342)), Icons.Filled.SportsSoccer, "⚽ 🎸 🎮", "Sports & Games")
        else ->
            VocabVisual(
                listOf(Color(0xFF312E81), Color(0xFF4F46E5)),
                Icons.Filled.MenuBook,
                "📖 ✨ ✏️",
                "Vocabulary • Cat #$categoryId"
            )
    }
}

@Composable
private fun CardFront(card: VocabularyCardEntity, onReveal: () -> Unit) {
    val visual = remember(card.id) { resolveVocabVisual(card.word, card.exampleSentence, card.categoryId) }
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        onClick = onReveal
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Banner visual temático no topo do card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(visual.gradientColors))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = visual.icon,
                                contentDescription = visual.label,
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "NÍVEL ${card.levelId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = visual.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Text(text = visual.emojis, fontSize = 20.sp)
                }
            }

            // Conteúdo central de desafio
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            visual.gradientColors.first().copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QuestionMark,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = visual.gradientColors.first()
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Definição como dica
                Text(
                    text = card.definition,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(32.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        "Qual é a palavra em inglês?",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    "Toque no card para revelar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun CardBack(
    card: VocabularyCardEntity,
    ttsManager: TtsManager?,
    ttsState: TtsState,
    onRate: (SrsRating) -> Unit
) {
    val visual = remember(card.id) { resolveVocabVisual(card.word, card.exampleSentence, card.categoryId) }
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cabeçalho compacto com tema e áudio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(visual.gradientColors))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.White
                        )
                        Text(
                            text = visual.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(text = visual.emojis, fontSize = 18.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Palavra principal com áudio
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = card.word,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = visual.gradientColors.first(),
                        textAlign = TextAlign.Center
                    )
                    if (ttsManager != null) {
                        Spacer(Modifier.width(12.dp))
                        IconButton(
                            onClick = { ttsManager.speak(card.word) },
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    visual.gradientColors.first().copy(alpha = 0.14f),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Ouvir pronúncia",
                                tint = visual.gradientColors.first()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Definição
                Text(
                    text = card.definition,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                // Frase de exemplo
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "\"${card.exampleSentence}\"",
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                        if (ttsManager != null) {
                            Spacer(Modifier.height(8.dp))
                            IconButton(
                                onClick = { ttsManager.speak(card.exampleSentence, slow = true) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Ouvir frase",
                                    modifier = Modifier.size(20.dp),
                                    tint = visual.gradientColors.first()
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Pergunta de avaliação
                Text(
                    "Você lembrou?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Spacer(Modifier.height(12.dp))

                // Botões de avaliação
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingButton(
                        icon = Icons.Default.Close,
                        label = "Não",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onRate(SrsRating.AGAIN) }
                    )
                    RatingButton(
                        icon = Icons.Default.Refresh,
                        label = "Difícil",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onRate(SrsRating.HARD) }
                    )
                    RatingButton(
                        icon = Icons.Default.Check,
                        label = "Bom",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onRate(SrsRating.GOOD) }
                    )
                    RatingButton(
                        icon = Icons.Default.Check,
                        label = "Fácil",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onRate(SrsRating.EASY) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingButton(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .height(56.dp)
            .expressivePressMotion(interactionSource, pressedScale = 0.92f),
        shape = rememberMorphingCornerShape(
            interactionSource = interactionSource,
            restingRadius = 16.dp,
            pressedRadius = 26.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp
            )
        }
    }
}

// ─── Tela de conclusão ────────────────────────────────────────────────────────

@Composable
private fun DoneScreen(
    state: VocabularyUiState.Done,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Ícone de sucesso
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Sessão concluída!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "${state.reviewed} cards revisados",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatChip(label = "Novos", value = state.newCards.toString())
            StatChip(label = "Revisões", value = state.reviewedCards.toString())
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "O algoritmo FSRS agendou a próxima revisão\nde cada palavra automaticamente.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar ao início")
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Revisar mais")
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

/** Converte nameKey da categoria para label legível. */
private fun categoryDisplayName(nameKey: String): String = when (nameKey) {
    // Level 1
    "category_daily_life"        -> "Daily Life"
    "category_work"              -> "Work"
    "category_travel"            -> "Travel"
    // Level 2 - TI
    "category_it_support"        -> "IT Support"
    "category_hardware_software" -> "Hardware & SW"
    "category_networking_basics" -> "Networking"
    // Level 2 - Cotidiano
    "category_food_cooking"      -> "Food & Cooking"
    "category_health_body"       -> "Health & Body"
    // Level 3 - TI
    "category_software_dev"      -> "Software Dev"
    "category_databases"         -> "Databases"
    "category_cloud_basics"      -> "Cloud"
    // Level 3 - Cotidiano
    "category_shopping_money"    -> "Shopping & Money"
    "category_sports_leisure"    -> "Sports & Leisure"
    // Level 4 - TI
    "category_devops"            -> "DevOps"
    "category_security"          -> "Security"
    "category_architecture"      -> "Architecture"
    // Level 4 - Cotidiano
    "category_home_housing"      -> "Home & Housing"
    "category_relationships"     -> "Relationships"
    // Level 5 - TI
    "category_agile_pm"          -> "Agile & PM"
    "category_sre_reliability"   -> "SRE"
    "category_microservices"     -> "Microservices"
    // Level 5 - Cotidiano
    "category_media_culture"     -> "Media & Culture"
    "category_environment"       -> "Environment"
    // Level 6 - TI
    "category_tech_leadership"   -> "Leadership"
    "category_system_design"     -> "System Design"
    "category_tech_writing"      -> "Tech Writing"
    // Level 6 - Cotidiano
    "category_society_politics"  -> "Society & Politics"
    "category_idioms_expressions"-> "Idioms"
    else -> nameKey.removePrefix("category_")
        .replace("_", " ")
        .split(" ")
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
}
