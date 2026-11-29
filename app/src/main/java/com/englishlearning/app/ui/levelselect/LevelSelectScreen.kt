package com.englishlearning.app.ui.levelselect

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.englishlearning.app.domain.model.Level
import com.englishlearning.app.ui.components.expressivePressMotion
import com.englishlearning.app.ui.components.rememberMorphingCornerShape

// ---------------------------------------------------------------------------
// LevelSelectScreen — Ponto de entrada
// ---------------------------------------------------------------------------

/**
 * Tela de seleção de nível de dificuldade.
 *
 * Coleta [LevelSelectViewModel.uiState] via [collectAsStateWithLifecycle] e
 * delega a renderização conforme o estado atual (carregando, lista, erro).
 *
 * Requisito 6.3: exibir quais níveis estão desbloqueados, em progresso e bloqueados.
 * Requisito 6.5: exibir a taxa de progresso por nível.
 *
 * @param onNavigateToCategorySelect  Callback invocado ao selecionar um nível desbloqueado.
 * @param onNavigateBack              Callback ao pressionar o botão Voltar.
 * @param viewModel                   ViewModel injetado via Hilt.
 */
@Composable
fun LevelSelectScreen(
    onNavigateToCategorySelect: (levelId: Int) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    viewModel: LevelSelectViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LevelSelectScaffold(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onLevelSelected = onNavigateToCategorySelect,
        onRetry = viewModel::loadLevels
    )
}

// ---------------------------------------------------------------------------
// LevelSelectScaffold — Layout com Scaffold
// ---------------------------------------------------------------------------

/**
 * Scaffold da tela de seleção de nível com TopAppBar e conteúdo condicional.
 *
 * @param uiState           Estado atual da tela.
 * @param onNavigateBack    Callback ao pressionar o botão Voltar.
 * @param onLevelSelected   Callback ao pressionar um card de nível desbloqueado.
 * @param onRetry           Callback ao pressionar Tentar Novamente em caso de erro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectScaffold(
    uiState: LevelSelectUiState,
    onNavigateBack: () -> Unit,
    onLevelSelected: (levelId: Int) -> Unit,
    onRetry: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Selecionar Nível",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> LevelSelectLoadingIndicator(
                modifier = Modifier.padding(innerPadding)
            )
            uiState.error != null -> LevelSelectErrorScreen(
                message = uiState.error,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding)
            )
            else -> LevelSelectContent(
                levels = uiState.levels,
                onLevelSelected = onLevelSelected,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// LevelSelectContent — Lista de níveis
// ---------------------------------------------------------------------------

/**
 * Exibe a lista de níveis disponíveis como cards verticais.
 *
 * Requisito 6.3: cada card indica o status do nível (desbloqueado/em progresso/bloqueado).
 * Requisito 6.5: cada card exibe a taxa de progresso com LinearProgressIndicator.
 *
 * @param levels          Lista de [LevelWithProgress] carregada pelo ViewModel.
 * @param onLevelSelected Callback ao tocar em um nível desbloqueado.
 * @param modifier        Modifier de layout.
 */
@Composable
fun LevelSelectContent(
    levels: List<LevelWithProgress>,
    onLevelSelected: (levelId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = levels, key = { it.level.id }) { levelWithProgress ->
            LevelCard(
                levelWithProgress = levelWithProgress,
                onLevelSelected = onLevelSelected
            )
        }
    }
}

// ---------------------------------------------------------------------------
// LevelCard — Card de nível individual
// ---------------------------------------------------------------------------

/**
 * Determina o status de exibição de um nível baseado no desbloqueio e progresso.
 *
 * - LOCKED: nível bloqueado — não pode ser selecionado.
 * - UNLOCKED: nível desbloqueado, sem progresso ainda.
 * - IN_PROGRESS: nível desbloqueado com progresso parcial (> 0% e < 100%).
 * - COMPLETED: nível com 100% de progresso.
 */
private enum class LevelStatus { LOCKED, UNLOCKED, IN_PROGRESS, COMPLETED }

private fun LevelWithProgress.resolveStatus(): LevelStatus = when {
    !level.isUnlocked -> LevelStatus.LOCKED
    progressPercent >= 1.0f -> LevelStatus.COMPLETED
    progressPercent > 0f -> LevelStatus.IN_PROGRESS
    else -> LevelStatus.UNLOCKED
}

private data class LevelVisualTheme(
    val cefrCode: String,
    val emoji: String,
    val subtitle: String,
    val gradientColors: List<Color>
)

private fun resolveLevelTheme(levelId: Int): LevelVisualTheme = when (levelId) {
    1 -> LevelVisualTheme("A1", "🌱", "Fundamentos e primeiras conversas", listOf(Color(0xFF059669), Color(0xFF10B981)))
    2 -> LevelVisualTheme("A2", "🚀", "Rotina diária, TI básica e saúde", listOf(Color(0xFF0D9488), Color(0xFF14B8A6)))
    3 -> LevelVisualTheme("A2+", "💬", "Dev, cloud, finanças e situações reais", listOf(Color(0xFF2563EB), Color(0xFF3B82F6)))
    4 -> LevelVisualTheme("B1", "🎯", "DevOps, segurança e relações", listOf(Color(0xFF4F46E5), Color(0xFF6366F1)))
    5 -> LevelVisualTheme("B2", "⚡", "Arquitetura ágil, SRE e cultura", listOf(Color(0xFF7C3AED), Color(0xFF8B5CF6)))
    else -> LevelVisualTheme("C1", "👑", "Liderança técnica e fluência avançada", listOf(Color(0xFFD97706), Color(0xFFF59E0B)))
}

private fun formatLevelTitle(nameKey: String): String =
    if (nameKey.startsWith("level_")) {
        nameKey.removePrefix("level_")
            .replace("_", " ")
            .split(" ")
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
    } else {
        nameKey
    }

/**
 * Card de nível exibindo trilha CEFR, badge gradiente, status, barra de progresso e
 * contagem de exercícios concluídos.
 */
@Composable
fun LevelCard(
    levelWithProgress: LevelWithProgress,
    onLevelSelected: (levelId: Int) -> Unit
) {
    val status = levelWithProgress.resolveStatus()
    val isLocked = status == LevelStatus.LOCKED
    val theme = resolveLevelTheme(levelWithProgress.level.id)
    val accentColor = theme.gradientColors.first()
    val titleText = formatLevelTitle(levelWithProgress.level.nameKey)
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isLocked) 0.65f else 1f)
            .then(if (!isLocked) Modifier.expressivePressMotion(interactionSource) else Modifier),
        shape = if (isLocked) {
            RoundedCornerShape(22.dp)
        } else {
            rememberMorphingCornerShape(interactionSource, restingRadius = 22.dp, pressedRadius = 32.dp)
        },
        onClick = {
            if (!isLocked) {
                onLevelSelected(levelWithProgress.level.id)
            }
        },
        enabled = !isLocked,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isLocked) 0.dp else 3.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isLocked) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge CEFR com gradiente colorido
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isLocked) {
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(theme.gradientColors)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isLocked) "🔒" else theme.emoji,
                            fontSize = 16.sp
                        )
                        Text(
                            text = theme.cefrCode,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isLocked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Pill de status
                        val (pillBg, pillFg, pillText) = when (status) {
                            LevelStatus.LOCKED -> Triple(
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                MaterialTheme.colorScheme.outline,
                                "Bloqueado"
                            )
                            LevelStatus.COMPLETED -> Triple(
                                Color(0xFF10B981).copy(alpha = 0.16f),
                                Color(0xFF047857),
                                "Concluído ✓"
                            )
                            LevelStatus.IN_PROGRESS -> Triple(
                                accentColor.copy(alpha = 0.14f),
                                accentColor,
                                "Em progresso"
                            )
                            LevelStatus.UNLOCKED -> Triple(
                                accentColor.copy(alpha = 0.14f),
                                accentColor,
                                "Disponível"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pillBg
                        ) {
                            Text(
                                text = pillText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pillFg
                            )
                        }
                    }

                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isLocked) {
                Spacer(modifier = Modifier.height(14.dp))
                val animatedProgress by animateFloatAsState(
                    targetValue = levelWithProgress.progressPercent.coerceIn(0f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "level_progress_spring"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (status == LevelStatus.COMPLETED) Color(0xFF10B981) else accentColor,
                    trackColor = accentColor.copy(alpha = 0.15f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (status == LevelStatus.COMPLETED) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.LockOpen
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (status == LevelStatus.COMPLETED) Color(0xFF10B981) else accentColor
                        )
                        Text(
                            text = "${levelWithProgress.completedExercises} / ${levelWithProgress.totalExercises} exercícios",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${(levelWithProgress.progressPercent * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (status == LevelStatus.COMPLETED) Color(0xFF10B981) else accentColor
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Nível bloqueado",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "Conclua os exercícios do nível anterior para desbloquear",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// LoadingIndicator — Estado de carregamento
// ---------------------------------------------------------------------------

/**
 * Indicador de carregamento centralizado na tela de seleção de nível.
 */
@Composable
fun LevelSelectLoadingIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

// ---------------------------------------------------------------------------
// ErrorScreen — Estado de erro (Req. 12.7)
// ---------------------------------------------------------------------------

/**
 * Tela de erro exibida quando o carregamento dos níveis falha.
 *
 * Requisito 12.7: mensagem de erro amigável com opção de retry.
 *
 * @param message  Mensagem de erro a ser exibida.
 * @param onRetry  Callback ao pressionar Tentar Novamente.
 * @param modifier Modifier de layout.
 */
@Composable
fun LevelSelectErrorScreen(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "😕",
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = "Não foi possível carregar os níveis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Tentar Novamente")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

@Preview(showBackground = true)
@Composable
private fun LevelSelectContentPreview() {    MaterialTheme {
        LevelSelectContent(
            levels = listOf(
                LevelWithProgress(
                    level = Level(
                        id = 1, nameKey = "Beginner", descriptionKey = "level_1_desc",
                        minScore = 0, maxScore = 500, isUnlocked = true, sortOrder = 1
                    ),
                    progressPercent = 0.65f,
                    completedExercises = 13,
                    totalExercises = 20
                ),
                LevelWithProgress(
                    level = Level(
                        id = 2, nameKey = "Elementary", descriptionKey = "level_2_desc",
                        minScore = 500, maxScore = 1500, isUnlocked = true, sortOrder = 2
                    ),
                    progressPercent = 0f,
                    completedExercises = 0,
                    totalExercises = 20
                ),
                LevelWithProgress(
                    level = Level(
                        id = 3, nameKey = "Intermediate", descriptionKey = "level_3_desc",
                        minScore = 1500, maxScore = 3000, isUnlocked = false, sortOrder = 3
                    ),
                    progressPercent = 0f,
                    completedExercises = 0,
                    totalExercises = 20
                )
            ),
            onLevelSelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LevelCardLockedPreview() {
    MaterialTheme {
        LevelCard(
            levelWithProgress = LevelWithProgress(
                level = Level(
                    id = 3, nameKey = "Intermediate", descriptionKey = "level_3_desc",
                    minScore = 1500, maxScore = 3000, isUnlocked = false, sortOrder = 3
                ),
                progressPercent = 0f,
                completedExercises = 0,
                totalExercises = 20
            ),
            onLevelSelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LevelSelectLoadingPreview() {
    MaterialTheme {
        LevelSelectLoadingIndicator()
    }
}
