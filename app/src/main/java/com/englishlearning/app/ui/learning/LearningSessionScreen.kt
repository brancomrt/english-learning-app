package com.englishlearning.app.ui.learning

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightbulbCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.englishlearning.app.domain.model.Achievement
import com.englishlearning.app.domain.model.ExerciseMode
import com.englishlearning.app.ui.components.TtsButton
import com.englishlearning.app.ui.components.rememberTtsManager
import com.englishlearning.app.domain.model.Hint
import com.englishlearning.app.domain.model.HintType
import com.englishlearning.app.domain.model.QuestionType
import com.englishlearning.app.ui.components.AchievementUnlockDialog
import com.englishlearning.app.ui.components.ExpressiveFloatingToolbar
import com.englishlearning.app.ui.components.LevelUnlockedDialog
import com.englishlearning.app.ui.components.expressivePressMotion
import com.englishlearning.app.ui.components.parseLevelNumberFromKey
import com.englishlearning.app.ui.components.rememberMorphingCornerShape

const val LEARNING_SESSION_ROUTE = "learning_session/{levelId}/{categoryId}"

@Composable
fun LearningSessionScreen(
    navController: NavController,
    backStackEntry: NavBackStackEntry,
    viewModel: LearningViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingAchievement by remember { mutableStateOf<Achievement?>(null) }

    LaunchedEffect(Unit) {
        val levelId = backStackEntry.arguments?.getInt("levelId") ?: 0
        val categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0
        viewModel.startSession(levelId, categoryId)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LearningEvent.ShowFeedback -> {}
                is LearningEvent.AchievementUnlocked -> pendingAchievement = event.achievement
                LearningEvent.SessionFinished -> {
                    navController.navigate("session_summary") {
                        popUpTo(LEARNING_SESSION_ROUTE) { inclusive = true }
                    }
                }
            }
        }
    }

    pendingAchievement?.let { achievement ->
        val levelNumber = parseLevelNumberFromKey(achievement.achievementKey)
        if (levelNumber != null) {
            LevelUnlockedDialog(levelNumber = levelNumber, onDismiss = { pendingAchievement = null })
        } else {
            AchievementUnlockDialog(achievement = achievement, onDismiss = { pendingAchievement = null })
        }
    }

    Scaffold { innerPadding ->
        when (val state = uiState) {
            is LearningUiState.Idle,
            is LearningUiState.Loading -> LoadingContent(modifier = Modifier.padding(innerPadding))

            is LearningUiState.ExerciseActive -> ExerciseContent(
                state = state,
                onSubmit = { answer -> viewModel.submitAnswer(answer) },
                onHint = { viewModel.requestHint() },
                onRevealAnswer = { viewModel.revealAnswer() },
                onNext = { viewModel.moveToNext() },
                onClearResult = { viewModel.clearLastResult() },
                onAbandon = { navController.popBackStack() },
                modifier = Modifier.padding(innerPadding)
            )

            is LearningUiState.SessionComplete -> LoadingContent(modifier = Modifier.padding(innerPadding))

            is LearningUiState.Error -> ErrorContent(
                message = state.message,
                onRetry = { navController.popBackStack() },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseContent(
    state: LearningUiState.ExerciseActive,
    onSubmit: (String) -> Unit,
    onHint: () -> Unit,
    onRevealAnswer: () -> Unit,
    onNext: () -> Unit,
    onClearResult: () -> Unit,
    onAbandon: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val exercise = state.exercise
    var questionInput by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val hasResult = state.lastValidationResult != null
    val canRequestMoreHints = state.revealedHints.size < exercise.hints.size

    // TTS para reprodução de áudio
    val (ttsManager, ttsState) = rememberTtsManager()

    // Controla exibição do diálogo de abandono
    var showAbandonDialog by rememberSaveable { mutableStateOf(false) }

    // Diálogo de confirmação de abandono
    if (showAbandonDialog) {
        AlertDialog(
            onDismissRequest = { showAbandonDialog = false },
            title = { Text("Abandonar sessão?") },
            text = { Text("Seu progresso nesta sessão será perdido. Tem certeza que deseja sair?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAbandonDialog = false
                        onAbandon()
                    }
                ) { Text("Abandonar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonDialog = false }) { Text("Continuar") }
            }
        )
    }

    // Controla exibição do bottom sheet de teoria gramatical
    var showTheorySheet by rememberSaveable { mutableStateOf(false) }

    // Lança o reconhecedor de voz do sistema em inglês
    val launchSpeech = rememberSpeechLauncher { transcribed ->
        questionInput = transcribed
    }

    LaunchedEffect(state.currentIndex) {
        questionInput = ""
        focusRequester.requestFocus()
    }

    val primaryAnswer = remember(exercise.id) {
        exercise.acceptedAnswers.firstOrNull { it.isPrimary }
            ?: exercise.acceptedAnswers.firstOrNull()
    }

    // Bottom sheet de teoria gramatical
    if (showTheorySheet) {
        GrammarTheorySheet(
            grammarFocus = exercise.grammarFocus,
            onDismiss = { showTheorySheet = false }
        )
    }

    Scaffold(
        topBar = {
            ExerciseTopBar(
                currentIndex = state.currentIndex + 1,
                totalExercises = state.totalExercises,
                sessionXp = state.sessionXp,
                onAbandon = { showAbandonDialog = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isAnswerMode = exercise.exerciseMode == ExerciseMode.ANSWER_FROM_QUESTION
                QuestionTypeChip(
                    questionType = exercise.questionType,
                    isAnswerMode = isAnswerMode
                )

                exercise.contextText?.takeIf { it.isNotBlank() }?.let { ctx ->
                    ContextCard(contextText = ctx)
                }

                AnswerCard(
                    displayText = exercise.displayText,
                    label = if (isAnswerMode) "Pergunta" else "Resposta",
                    onSpeak = { ttsManager.speak(exercise.displayText) },
                    ttsManager = ttsManager,
                    ttsState = ttsState
                )

                // Botão de teoria gramatical
                if (!hasResult) {
                    androidx.compose.material3.TextButton(
                        onClick = { showTheorySheet = true },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "📖 Ver teoria",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Campo de texto em largura total
                val inputLabel = if (isAnswerMode) "Digite ou fale a resposta em inglês" else "Digite ou fale a pergunta em inglês"
                val inputPlaceholder = if (isAnswerMode) "Ex.: Yes, I do. / No, I don't." else "Ex.: What is your name?"
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    shape = RoundedCornerShape(18.dp),
                    label = { Text(inputLabel) },
                    placeholder = { Text(inputPlaceholder) },
                    enabled = !hasResult,
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (questionInput.isNotBlank() && !hasResult) {
                                onSubmit(questionInput)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (!hasResult) {
                    SubmitHintButtons(
                        canSubmit = questionInput.isNotBlank(),
                        canShowHint = canRequestMoreHints,
                        canRevealAnswer = !state.answerRevealed,
                        onVoice = launchSpeech,
                        onSubmit = { onSubmit(questionInput) },
                        onHint = onHint,
                        onRevealAnswer = onRevealAnswer
                    )
                }

                // Resposta revelada inline (antes de submeter)
                if (state.answerRevealed && primaryAnswer != null && !hasResult) {
                    AcceptedAnswerReveal(
                        primaryAnswer = primaryAnswer,
                        acceptedAnswers = exercise.acceptedAnswers
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Próximo exercício →")
                    }
                }

                // Dicas reveladas inline (antes de submeter a resposta)
                if (!hasResult && state.revealedHints.isNotEmpty()) {
                    InlineHintsSection(hints = state.revealedHints)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            state.lastValidationResult?.let { result ->
                FeedbackScreen(
                    result = result,
                    xpEarned = state.sessionXp,
                    attemptCount = state.attemptCount,
                    revealedHints = state.revealedHints,
                    primaryAnswer = primaryAnswer,
                    acceptedAnswers = exercise.acceptedAnswers,
                    onNext = onNext,
                    onTryAgain = {
                        questionInput = ""
                        onClearResult()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseTopBar(
    currentIndex: Int,
    totalExercises: Int,
    sessionXp: Int = 0,
    onAbandon: () -> Unit = {}
) {
    val progress = (currentIndex.toFloat() / totalExercises.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Exercício $currentIndex de $totalExercises",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (sessionXp > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "⭐ +$sessionXp XP",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onAbandon) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Abandonar sessão"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface
            )
        )
        val animatedProgress by animateFloatAsState(
            targetValue = progress,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "session_progress_spring"
        )
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun QuestionTypeChip(questionType: QuestionType, isAnswerMode: Boolean = false) {
    FilterChip(
        selected = true,
        onClick = {},
        label = {
            val label = if (isAnswerMode) "Formule a resposta" else questionType.displayName()
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        },
        leadingIcon = {
            Icon(imageVector = Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    )
}

@Composable
private fun ContextCard(contextText: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Contexto",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp).padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = "Contexto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(text = contextText, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

private data class SessionCardVisual(
    val icon: ImageVector,
    val emojis: String,
    val themeLabel: String,
    val gradientColors: List<Color>
)

private fun resolveSessionVisual(text: String): SessionCardVisual {
    val t = text.lowercase()
    fun hasAny(vararg words: String) = words.any { t.contains(it) }
    return when {
        hasAny("dog", "cat", "bird", "animal", "horse", "cow", "sheep", "elephant", "mouse", "monkey", "fish", "tree", "flower", "garden") ->
            SessionCardVisual(Icons.Filled.Pets, "🐶 🐱 🌳", "Nature & Animals", listOf(Color(0xFF1B5E20), Color(0xFF43A047)))
        hasAny("best", "charlie", "kate", "family", "mother", "father", "son", "daughter", "wife", "husband", "friend", "work", "office", "team", "meeting", "boss") ->
            SessionCardVisual(Icons.Filled.Groups, "👨‍👩‍👧‍👦 💼 💬", "People & Work", listOf(Color(0xFF0D47A1), Color(0xFF1E88E5)))
        hasAny("colour", "color", "black", "white", "red", "green", "blue", "yellow", "purple", "pink", "brown") ->
            SessionCardVisual(Icons.Filled.Palette, "🎨 🌈 🖍️", "Colours & Style", listOf(Color(0xFF4A148C), Color(0xFF8E24AA)))
        hasAny("shirt", "trousers", "jacket", "shoe", "hat", "dress", "suit", "tie", "clothes", "wear") ->
            SessionCardVisual(Icons.Filled.Checkroom, "👗 👔 👟", "Clothes & Wearing", listOf(Color(0xFF880E4F), Color(0xFFD81B60)))
        hasAny("number", "plus", "minus", "hundred", "million", "money", "price", "cost", "pay", "salary", "budget") ->
            SessionCardVisual(Icons.Filled.Calculate, "🔢 💳 📊", "Numbers & Finance", listOf(Color(0xFF283593), Color(0xFF3949AB)))
        hasAny("head", "hand", "eye", "doctor", "hospital", "health", "sick", "medicine", "body") ->
            SessionCardVisual(Icons.Filled.Favorite, "❤️ 🩺 🖐️", "Body & Health", listOf(Color(0xFFB71C1C), Color(0xFFE53935)))
        hasAny("travel", "airport", "flight", "hotel", "train", "bus", "car", "city", "country", "brazil", "england", "world") ->
            SessionCardVisual(Icons.Filled.Public, "✈️ 🌍 🗺️", "Travel & Places", listOf(Color(0xFF004D40), Color(0xFF00897B)))
        hasAny("food", "eat", "drink", "coffee", "tea", "breakfast", "lunch", "dinner", "restaurant", "cake", "cook") ->
            SessionCardVisual(Icons.Filled.Restaurant, "🍽️ ☕ 🎂", "Food & Dining", listOf(Color(0xFFE65100), Color(0xFFFB8C00)))
        hasAny("sun", "rain", "weather", "winter", "summer", "morning", "tomorrow", "yesterday", "week", "month") ->
            SessionCardVisual(Icons.Filled.WbSunny, "☀️ 📅 🌧️", "Time & Weather", listOf(Color(0xFF01579B), Color(0xFF039BE5)))
        hasAny("football", "sport", "music", "guitar", "piano", "movie", "game", "play") ->
            SessionCardVisual(Icons.Filled.SportsSoccer, "⚽ 🎸 🎮", "Leisure & Sports", listOf(Color(0xFF33691E), Color(0xFF7CB342)))
        else ->
            SessionCardVisual(Icons.Filled.RecordVoiceOver, "🗣️ 💬 ✨", "Active Conversation", listOf(Color(0xFF312E81), Color(0xFF4F46E5)))
    }
}

@Composable
private fun AnswerCard(
    displayText: String,
    label: String = "Resposta",
    onSpeak: (() -> Unit)? = null,
    ttsManager: com.englishlearning.app.ui.components.TtsManager? = null,
    ttsState: com.englishlearning.app.ui.components.TtsState = com.englishlearning.app.ui.components.TtsState.IDLE
) {
    val visual = remember(displayText) { resolveSessionVisual(displayText) }
    val modeBadge = if (label == "Pergunta") "💬 Formule a RESPOSTA" else "🗣️ Formule a PERGUNTA"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabeçalho temático com gradiente e ícone
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(visual.gradientColors))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = visual.themeLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = visual.themeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = modeBadge,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = visual.emojis, fontSize = 18.sp)
                        if (ttsManager != null) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.85f)
                            ) {
                                TtsButton(
                                    text = displayText,
                                    manager = ttsManager,
                                    state = ttsState,
                                    size = 18.dp
                                )
                            }
                        }
                    }
                }
            }

            // Corpo do texto principal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SubmitHintButtons(
    canSubmit: Boolean,
    canShowHint: Boolean,
    canRevealAnswer: Boolean,
    onVoice: () -> Unit = {},
    onSubmit: () -> Unit,
    onHint: () -> Unit,
    onRevealAnswer: () -> Unit
) {
    val micInteraction = remember { MutableInteractionSource() }
    val submitInteraction = remember { MutableInteractionSource() }

    ExpressiveFloatingToolbar {
        FilledTonalIconButton(
            onClick = onVoice,
            interactionSource = micInteraction,
            modifier = Modifier
                .size(48.dp)
                .expressivePressMotion(micInteraction, pressedScale = 0.9f)
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Responder por voz"
            )
        }

        if (canShowHint) {
            FilledTonalIconButton(
                onClick = onHint,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LightbulbCircle,
                    contentDescription = "Dica"
                )
            }
        }

        if (canRevealAnswer) {
            FilledTonalIconButton(
                onClick = onRevealAnswer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = "Ver resposta"
                )
            }
        }

        Button(
            onClick = onSubmit,
            enabled = canSubmit,
            interactionSource = submitInteraction,
            shape = rememberMorphingCornerShape(
                interactionSource = submitInteraction,
                restingRadius = 26.dp,
                pressedRadius = 14.dp
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .expressivePressMotion(submitInteraction)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Verificar", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Algo deu errado", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry) { Text(text = "Voltar") }
    }
}

@Preview(showBackground = true)
@Composable
private fun AnswerCardPreview() {
    MaterialTheme { AnswerCard(displayText = "I work from home three days a week.") }
}

@Preview(showBackground = true)
@Composable
private fun ContextCardPreview() {
    MaterialTheme { ContextCard(contextText = "— I've been really busy lately.") }
}

@Preview(showBackground = true)
@Composable
private fun QuestionTypeChipPreview() {
    MaterialTheme { QuestionTypeChip(questionType = QuestionType.WH_HOW) }
}

// ---------------------------------------------------------------------------
// Inline hints — exibidas antes de submeter a resposta
// ---------------------------------------------------------------------------

/**
 * Exibe as dicas reveladas diretamente na tela do exercício,
 * antes de o usuário submeter a resposta.
 * Isso garante que o botão "Dica" tenha um efeito visível imediato.
 */
@Composable
private fun InlineHintsSection(hints: List<Hint>) {
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LightbulbCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Dicas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            hints.forEach { hint ->
                val isAnswer = hint.hintType == HintType.ANSWER
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = if (isAnswer)
                        MaterialTheme.colorScheme.tertiaryContainer
                    else
                        MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${hint.hintOrder}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.width(20.dp)
                        )
                        Text(
                            text = hint.hintText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAnswer)
                                MaterialTheme.colorScheme.onTertiaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
