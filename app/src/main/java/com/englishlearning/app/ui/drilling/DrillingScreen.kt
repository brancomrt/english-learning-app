package com.englishlearning.app.ui.drilling

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.englishlearning.app.ui.components.ExpressiveFloatingToolbar
import com.englishlearning.app.ui.components.TtsManager
import com.englishlearning.app.ui.components.TtsState
import com.englishlearning.app.ui.components.expressivePressMotion
import com.englishlearning.app.ui.components.rememberMorphingCornerShape
import com.englishlearning.app.ui.components.rememberTtsManager
import com.englishlearning.app.ui.learning.rememberSpeechLauncher
import com.englishlearning.app.ui.theme.LocalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrillingScreen(
    navController: NavController,
    viewModel: DrillingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val (ttsManager, ttsState) = rememberTtsManager()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("⚡ Fast Q&A Drilling") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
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
                is DrillUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is DrillUiState.Question -> QuestionScreen(
                    state = state,
                    ttsManager = ttsManager,
                    ttsState = ttsState,
                    onSubmit = viewModel::submitAnswer,
                    onNext = viewModel::next,
                    onSelectDirection = viewModel::setDirection,
                    onSelectStage = viewModel::setStageFilter,
                    onSelectLesson = viewModel::setLessonFilter,
                    onTogglePause = viewModel::togglePause
                )
                is DrillUiState.Done -> DoneScreen(
                    state = state,
                    onRestart = viewModel::restart,
                    onRetryWrong = viewModel::retryWrongDrills,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun QuestionScreen(
    state: DrillUiState.Question,
    ttsManager: TtsManager?,
    ttsState: TtsState,
    onSubmit: (String) -> Unit,
    onNext: () -> Unit,
    onSelectDirection: (DrillDirection) -> Unit,
    onSelectStage: (Int) -> Unit,
    onSelectLesson: (Int?) -> Unit,
    onTogglePause: () -> Unit
) {
    var input by rememberSaveable(
        state.index,
        state.direction,
        state.selectedStageFilter,
        state.selectedLessonFilter
    ) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val isTimed = state.timerTotalSeconds > 0
    val timerProgress by animateFloatAsState(
        targetValue = if (isTimed) {
            state.secondsLeft.toFloat() / state.timerTotalSeconds.toFloat().coerceAtLeast(1f)
        } else 1f,
        animationSpec = tween(900),
        label = "timer"
    )
    val sessionProgress by animateFloatAsState(
        targetValue = if (state.total > 0) state.index.toFloat() / state.total else 0f,
        animationSpec = tween(400),
        label = "session_progress"
    )

    val displayedPrompt = if (state.isReverse) state.drill.answer else state.drill.prompt
    val speechText = remember(displayedPrompt) {
        displayedPrompt.replace(Regex("\\s*\\([^)]*\\)"), "").trim()
    }
    LaunchedEffect(state.index, state.direction, state.selectedStageFilter, state.selectedLessonFilter) {
        kotlinx.coroutines.delay(200)
        ttsManager?.speak(speechText)
        if (!state.showResult) focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra de progresso linear da sessão
        LinearProgressIndicator(
            progress = { sessionProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        // Filtro rápido de Stage (Callan Stages 1 a 4 e 5+)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val stages = listOf(
                0 to "Todos",
                1 to "Stage 1",
                2 to "Stage 2",
                3 to "Stage 3",
                4 to "Stage 4",
                5 to "Stage 5+"
            )
            stages.forEach { (stageId, label) ->
                FilterChip(
                    selected = state.selectedStageFilter == stageId,
                    onClick = { onSelectStage(stageId) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        // Filtro rápido de Lição dentro do Stage selecionado
        if (state.availableLessons.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedLessonFilter == null,
                    onClick = { onSelectLesson(null) },
                    label = { Text("Todas lições", style = MaterialTheme.typography.labelSmall) }
                )
                state.availableLessons.forEach { lessonNum ->
                    FilterChip(
                        selected = state.selectedLessonFilter == lessonNum,
                        onClick = { onSelectLesson(lessonNum) },
                        label = { Text("Lição $lessonNum", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Seletor de direção Callan: Misto (Q↔A), Q -> Resposta, A -> Pergunta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            FilterChip(
                selected = state.direction == DrillDirection.MIXED,
                onClick = { onSelectDirection(DrillDirection.MIXED) },
                label = { Text("⚡ Misto (Q↔A)") }
            )
            FilterChip(
                selected = state.direction == DrillDirection.QUESTION_TO_ANSWER,
                onClick = { onSelectDirection(DrillDirection.QUESTION_TO_ANSWER) },
                label = { Text("Q → Resposta") }
            )
            FilterChip(
                selected = state.direction == DrillDirection.ANSWER_TO_QUESTION,
                onClick = { onSelectDirection(DrillDirection.ANSWER_TO_QUESTION) },
                label = { Text("A → Pergunta") }
            )
        }

        // Progresso, Timer circular, Combo Streak e Acertos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${state.index}/${state.total}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Timer circular + Pausa (ou modo sem tempo)
            if (isTimed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { timerProgress },
                            modifier = Modifier.size(46.dp),
                            color = when {
                                state.isPaused -> MaterialTheme.colorScheme.outline
                                state.secondsLeft > 8 -> MaterialTheme.colorScheme.primary
                                state.secondsLeft > 4 -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.error
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 4.dp
                        )
                        Text(
                            if (state.isPaused) "⏸" else "${state.secondsLeft}s",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!state.showResult) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (state.isPaused) "Retomar" else "Pausar",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        "∞ Livre",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.streak >= 2) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            "🔥 ${state.streak}x",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        "✅ ${state.score}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Card Visual do Exercício com Spring Motion
        AnimatedContent(
            targetState = state.index,
            transitionSpec = {
                (slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetX = { it / 3 }
                ) + fadeIn(spring(stiffness = Spring.StiffnessMedium))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        targetOffsetX = { -it / 3 }
                    ) + fadeOut(spring(stiffness = Spring.StiffnessMedium)))
            },
            label = "question"
        ) {
            val visual = remember(state.drill.id) { resolveDrillVisual(state.drill) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Banner Ilustrado do Quadro Callan (Wall Chart Visual)
                    DrillIllustrationBanner(
                        visual = visual,
                        level = state.drill.level,
                        lesson = state.drill.lesson,
                        isReverse = state.isReverse
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = displayedPrompt,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center
                        )

                        if (state.drill.context.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "🎯 Cue: ${state.drill.context}",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (state.drill.grammar.isNotBlank()) {
                            Text(
                                text = "📘 ${state.drill.grammar}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }

                        FilledTonalButton(
                            onClick = { ttsManager?.speak(speechText) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text("🔊 Ouvir novamente")
                        }
                    }
                }
            }
        }

        // Resultado (visível após responder)
        if (state.showResult) {
            ResultCard(
                wasCorrect = state.wasCorrect,
                questionText = state.drill.prompt,
                answerText = state.drill.answer,
                correctAnswer = state.correctAnswer,
                ttsManager = ttsManager,
                onNext = onNext
            )
        } else {
            val launchSpeech = rememberSpeechLauncher { transcribed ->
                input = transcribed
            }
            val micInteraction = remember { MutableInteractionSource() }
            val checkInteraction = remember { MutableInteractionSource() }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                shape = RoundedCornerShape(18.dp),
                label = { Text(if (state.isReverse) "Ask the question in English" else "Answer in English") },
                placeholder = { Text(if (state.isReverse) "Type or speak the question!" else "Full sentence!") },
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (input.isNotBlank()) onSubmit(input)
                    }
                )
            )

            // Floating Toolbar ergonômica para uso com uma só mão (Material 3 Expressive)
            ExpressiveFloatingToolbar {
                FilledTonalIconButton(
                    onClick = { ttsManager?.speak(speechText) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Ouvir"
                    )
                }

                FilledIconButton(
                    onClick = { launchSpeech() },
                    interactionSource = micInteraction,
                    modifier = Modifier
                        .size(50.dp)
                        .expressivePressMotion(micInteraction, pressedScale = 0.9f)
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = "Voice",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Button(
                    onClick = { if (input.isNotBlank()) onSubmit(input) },
                    enabled = input.isNotBlank(),
                    interactionSource = checkInteraction,
                    shape = rememberMorphingCornerShape(
                        interactionSource = checkInteraction,
                        restingRadius = 26.dp,
                        pressedRadius = 14.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .expressivePressMotion(checkInteraction)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Check", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

private data class DrillVisual(
    val icon: ImageVector,
    val sceneEmojis: String,
    val themeTitle: String,
    val gradientColors: List<Color>
)

private fun resolveDrillVisual(drill: Drill): DrillVisual {
    val combined = "${drill.prompt} ${drill.answer} ${drill.context} ${drill.grammar}".lowercase()
    return when {
        combined.containsAny("dog", "cat", "mouse", "mice", "giraffe", "penguin", "elephant", "monkey", "tiger", "whale", "frog", "kangaroo", "bird", "spider", "snake", "rabbit", "tortoise", "puppy", "kitten", "pet", "animal", "zoo") ->
            DrillVisual(
                icon = Icons.Filled.Pets,
                sceneEmojis = "🐶 🐱 🦒 🐧",
                themeTitle = "Animals & Nature",
                gradientColors = listOf(Color(0xFF1B5E20), Color(0xFF43A047))
            )
        combined.containsAny("best", "charlie", "kate", "miller", "leo", "emma", "family", "mother", "father", "mum", "dad", "son", "daughter", "wife", "husband", "married", "single", "grandma", "grandpa", "grandmother", "grandfather", "teenager", "boy", "girl", "man", "woman", "people") ->
            DrillVisual(
                icon = Icons.Filled.Groups,
                sceneEmojis = "👨‍👩‍👧‍👦 👦 👧",
                themeTitle = "People & Family",
                gradientColors = listOf(Color(0xFF0D47A1), Color(0xFF1E88E5))
            )
        combined.containsAny("colour", "color", "black", "white", "red", "green", "blue", "yellow", "purple", "grey", "pink", "brown") ->
            DrillVisual(
                icon = Icons.Filled.Palette,
                sceneEmojis = "🎨 🌈 🖍️",
                themeTitle = "Colours & Charts",
                gradientColors = listOf(Color(0xFF4A148C), Color(0xFF8E24AA))
            )
        combined.containsAny("shirt", "trousers", "shorts", "jacket", "shoe", "boot", "sock", "hat", "dress", "skirt", "suit", "tie", "jeans", "belt", "pocket", "pyjamas", "clothes", "wear", "glasses") ->
            DrillVisual(
                icon = Icons.Filled.Checkroom,
                sceneEmojis = "👗 👔 👟 🎩",
                themeTitle = "Clothes & Wearing",
                gradientColors = listOf(Color(0xFF880E4F), Color(0xFFD81B60))
            )
        combined.containsAny("plus", "minus", "equals", "quarter", "twice", "number", "how much is", "sixty", "hundred", "million", "first", "second", "third", "fourth", "last") ->
            DrillVisual(
                icon = Icons.Filled.Calculate,
                sceneEmojis = "🔢 ➕ ➖ 🟰",
                themeTitle = "Numbers & Counting",
                gradientColors = listOf(Color(0xFF283593), Color(0xFF3949AB))
            )
        combined.containsAny("head", "face", "chin", "mouth", "nose", "eye", "ear", "hair", "tongue", "foot", "feet", "leg", "knee", "neck", "shoulder", "arm", "wrist", "finger", "thumb", "hand", "heart", "body", "sneeze", "cough", "doctor", "nurse", "hospital") ->
            DrillVisual(
                icon = Icons.Filled.Favorite,
                sceneEmojis = "🖐️ 👀 👂 ❤️",
                themeTitle = "Body & Health",
                gradientColors = listOf(Color(0xFFB71C1C), Color(0xFFE53935))
            )
        combined.containsAny("england", "brazil", "france", "spain", "italy", "germany", "india", "china", "japan", "british", "brazilian", "country", "world", "map", "island", "lake", "sea", "forest", "countryside", "mountain", "car", "bus", "train", "bicycle", "lorry", "truck", "plane") ->
            DrillVisual(
                icon = Icons.Filled.Public,
                sceneEmojis = "🌍 🗺️ 🚲 ✈️",
                themeTitle = "World, Places & Travel",
                gradientColors = listOf(Color(0xFF004D40), Color(0xFF00897B))
            )
        combined.containsAny("food", "eat", "drink", "cake", "sugar", "sweet", "ice cream", "biscuit", "lemon", "pasta", "bread", "toast", "breakfast", "lunch", "dinner", "kitchen", "cup", "glass", "birthday", "party") ->
            DrillVisual(
                icon = Icons.Filled.Restaurant,
                sceneEmojis = "🎂 🍎 🍦 ☕",
                themeTitle = "Food & Celebrations",
                gradientColors = listOf(Color(0xFFE65100), Color(0xFFFB8C00))
            )
        combined.containsAny("rain", "rainy", "windy", "snow", "snowman", "snowball", "sun", "weather", "winter", "summer", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday", "january", "month", "week", "yesterday", "tomorrow") ->
            DrillVisual(
                icon = Icons.Filled.WbSunny,
                sceneEmojis = "☀️ 🌧️ ⛄ 📅",
                themeTitle = "Time, Calendar & Weather",
                gradientColors = listOf(Color(0xFF01579B), Color(0xFF039BE5))
            )
        combined.containsAny("guitar", "piano", "football", "basketball", "tennis", "racket", "golf", "rugby", "swim", "play", "toy", "game") ->
            DrillVisual(
                icon = Icons.Filled.SportsSoccer,
                sceneEmojis = "🎸 🎹 ⚽ 🎾",
                themeTitle = "Sports, Music & Games",
                gradientColors = listOf(Color(0xFF33691E), Color(0xFF7CB342))
            )
        else ->
            DrillVisual(
                icon = Icons.Filled.MenuBook,
                sceneEmojis = "📖 ✏️ 🪑 🏫",
                themeTitle = "Classroom & Everyday Objects",
                gradientColors = listOf(Color(0xFF1A237E), Color(0xFF3F51B5))
            )
    }
}

private fun String.containsAny(vararg keywords: String): Boolean =
    keywords.any { this.contains(it) }

@Composable
private fun DrillIllustrationBanner(
    visual: DrillVisual,
    level: Int,
    lesson: Int,
    isReverse: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(visual.gradientColors))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = visual.themeTitle,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "STAGE $level • LESSON $lesson",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = visual.themeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = if (isReverse) "❓ Formule a PERGUNTA" else "🗣️ Formule a RESPOSTA",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
            Text(
                text = visual.sceneEmojis,
                fontSize = 24.sp,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun ResultCard(
    wasCorrect: Boolean,
    questionText: String,
    answerText: String,
    correctAnswer: String,
    ttsManager: TtsManager?,
    onNext: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (wasCorrect)
                MaterialTheme.colorScheme.tertiaryContainer
            else
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val contentColor = if (wasCorrect)
                MaterialTheme.colorScheme.onTertiaryContainer
            else
                MaterialTheme.colorScheme.onErrorContainer

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (wasCorrect) "✅ Excellent! Full sentence:" else "❌ Expected full response:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                TextButton(onClick = { ttsManager?.speak(correctAnswer) }) {
                    Text("🔊 Ouvir", color = contentColor, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Q: $questionText",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "A: $answerText",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "Repeat the full sentence out loud to lock it into memory!",
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.8f)
            )

            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (wasCorrect)
                        MaterialTheme.colorScheme.tertiary
                    else
                        MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("Next →", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DoneScreen(
    state: DrillUiState.Done,
    onRestart: () -> Unit,
    onRetryWrong: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            when {
                state.percentage >= 80 -> "🏆"
                state.percentage >= 50 -> "⭐"
                else -> "💪"
            },
            fontSize = 72.sp
        )
        Spacer(Modifier.height(16.dp))
        Text("Drill Complete!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "${state.score}/${state.total} correct (${state.percentage}%)",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.xpEarned > 0) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = "⭐ +${state.xpEarned} XP",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                state.percentage >= 80 -> "Excellent! 🏆 Fast & accurate Q&A reflex!"
                state.percentage >= 50 -> "Good progress! Keep practising full sentences."
                else -> "Keep going! Active repetition is the key to fluency."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        if (state.wrongCount > 0) {
            FilledTonalButton(
                onClick = onRetryWrong,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Praticar apenas as que errei (${state.wrongCount})",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
            Text("Drill Again", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(strings.back, style = MaterialTheme.typography.labelLarge)
        }
    }
}
