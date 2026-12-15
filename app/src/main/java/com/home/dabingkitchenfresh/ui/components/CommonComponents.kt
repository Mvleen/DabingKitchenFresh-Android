package com.home.dabingkitchenfresh.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.FreshnessStatus
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.service.KitchenTimer
import com.home.dabingkitchenfresh.service.KitchenTimerEngine
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import java.util.Locale

/**
 * 全屏看图预览载荷
 */
@Immutable
data class PreviewPhotoItem(
    val imageFilename: String,
    val title: String
)

/**
 * 统一樱花暖厨卡片容器
 */
@Composable
fun KitchenCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    containerColor: Color = KitchenTheme.colors.cardSurface,
    borderColor: Color = KitchenTheme.colors.cardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (KitchenTheme.colors.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * 顶部统计胶囊卡片（今日厨房 & 冰箱页复用）
 */
@Composable
fun MetricPillCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cardModifier = if (onClick != null) {
        modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(20.dp),
        color = KitchenTheme.colors.cardSurface,
        border = BorderStroke(1.dp, KitchenTheme.colors.cardBorder),
        shadowElevation = if (KitchenTheme.colors.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = KitchenTheme.colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = KitchenTheme.colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 空状态占位卡片
 */
@Composable
fun EmptyKitchenCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    KitchenCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(KitchenTheme.colors.subtleFill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KitchenTheme.colors.secondaryText,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = KitchenTheme.colors.secondaryText,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(4.dp))
                action()
            }
        }
    }
}

/**
 * Apple / HyperOS 风格环形保鲜倒计时
 */
@Composable
fun FreshnessRing(
    progress: Float,
    status: FreshnessStatus,
    daysRemaining: Int,
    size: Dp = 50.dp,
    strokeWidth: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val statusColor = Color(status.colorHex)
    val animatedProgress by animateFloatAsState(
        targetValue = if (daysRemaining < 0) 0f else progress.coerceIn(0.04f, 1.0f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "freshness_ring_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = statusColor.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0f) {
                drawArc(
                    color = statusColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        if (daysRemaining < 0) {
            Icon(
                imageVector = Icons.Rounded.PriorityHigh,
                contentDescription = "已过期",
                tint = statusColor,
                modifier = Modifier.size(size * 0.42f)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$daysRemaining",
                    fontSize = (size.value * 0.29f).sp,
                    lineHeight = (size.value * 0.32f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
                Text(
                    text = "天",
                    fontSize = (size.value * 0.17f).sp,
                    lineHeight = (size.value * 0.19f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KitchenTheme.colors.secondaryText
                )
            }
        }
    }
}

/**
 * 保鲜倒计时状态胶囊标签
 */
@Composable
fun FreshnessBadge(
    daysRemaining: Int,
    status: FreshnessStatus,
    modifier: Modifier = Modifier
) {
    val statusColor = Color(status.colorHex)
    val icon = when (status) {
        FreshnessStatus.EXPIRED -> Icons.Rounded.Error
        FreshnessStatus.URGENT -> Icons.Rounded.LocalFireDepartment
        FreshnessStatus.WARNING -> Icons.Rounded.WarningAmber
        FreshnessStatus.FRESH -> Icons.Rounded.CheckCircle
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(statusColor.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = FreshnessStatus.badgeText(daysRemaining),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            maxLines = 1
        )
    }
}

/**
 * 菜谱封面预览组件：有本地实拍图时使用 Coil 丝滑加载并支持点击看大图，无图时渲染主题渐变 + 居中 Emoji
 */
@Composable
fun RecipeCoverView(
    recipe: Recipe,
    imageStorage: ImageStorage,
    height: Dp = 156.dp,
    cornerRadius: Dp = 18.dp,
    onInspectPhoto: ((PreviewPhotoItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val filename = recipe.imageFilename
    val imageFile = remember(filename) {
        if (!filename.isNullOrBlank()) imageStorage.getImageFile(filename) else null
    }
    val hasPhoto = imageFile != null && imageFile.exists() && !filename.isNullOrBlank()
    val context = LocalContext.current

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .then(
                if (hasPhoto && onInspectPhoto != null && filename != null) {
                    Modifier.clickable {
                        onInspectPhoto(PreviewPhotoItem(imageFilename = filename, title = recipe.name))
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (hasPhoto && imageFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageFile)
                    .crossfade(true)
                    .build(),
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // 底部柔黑渐变，保障角标文案对比度
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.44f)
                        )
                    )
            )
            if (onInspectPhoto != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.46f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "高清大图",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(recipe.theme.gradientStartHex),
                                Color(recipe.theme.gradientEndHex)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 装饰柔光光晕
                Box(
                    modifier = Modifier
                        .size(height * 1.05f)
                        .offset(x = height * 0.42f, y = -height * 0.22f)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.13f))
                )
                Text(
                    text = recipe.emoji,
                    fontSize = minOf(56f, height.value * 0.40f).sp
                )
            }
        }
    }
}

/**
 * 食材缩略图（支持本地实拍图点击放大；无图时展示分类淡彩圆角 Emoji 徽章）
 */
@Composable
fun IngredientAvatarView(
    ingredient: Ingredient,
    imageStorage: ImageStorage,
    size: Dp = 48.dp,
    onInspectPhoto: ((PreviewPhotoItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val filename = ingredient.imageFilename
    val imageFile = remember(filename) {
        if (!filename.isNullOrBlank()) imageStorage.getImageFile(filename) else null
    }
    val hasPhoto = imageFile != null && imageFile.exists() && !filename.isNullOrBlank()
    val corner = RoundedCornerShape(size * 0.28f)
    val context = LocalContext.current

    if (hasPhoto && imageFile != null && filename != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(corner)
                .border(1.dp, Color.White.copy(alpha = 0.32f), corner)
                .then(
                    if (onInspectPhoto != null) {
                        Modifier.clickable {
                            onInspectPhoto(PreviewPhotoItem(imageFilename = filename, title = ingredient.name))
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageFile)
                    .crossfade(true)
                    .build(),
                contentDescription = ingredient.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(corner)
                .background(Color(ingredient.category.colorHex).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ingredient.emoji,
                fontSize = (size.value * 0.52f).sp
            )
        }
    }
}

/**
 * 全屏高清大图浏览器：支持双指捏合缩放、双击 2.5x 放大/还原、缩放态拖动平移与未缩放态下滑关闭
 */
@Composable
fun FullScreenImageDialog(
    item: PreviewPhotoItem,
    imageStorage: ImageStorage,
    onDismiss: () -> Unit
) {
    val imageFile = remember(item.imageFilename) { imageStorage.getImageFile(item.imageFilename) }
    val context = LocalContext.current

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }

    val resetTransform = {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        dismissDragY = 0f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        val bgAlpha = (1f - (abs(dismissDragY) / 420f)).coerceIn(0.30f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha))
        ) {
            if (imageFile != null && imageFile.exists()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.15f) {
                                        resetTransform()
                                    } else {
                                        scale = 2.5f
                                        offsetX = 0f
                                        offsetY = 0f
                                        dismissDragY = 0f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale > 1.02f) {
                                    dismissDragY = 0f
                                    val maxX = size.width * (nextScale - 1f) / 2f
                                    val maxY = size.height * (nextScale - 1f) / 2f
                                    offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                    offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .pointerInput(scale) {
                            if (scale <= 1.02f) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (abs(dismissDragY) > 160f) {
                                            onDismiss()
                                        } else {
                                            dismissDragY = 0f
                                        }
                                    },
                                    onDragCancel = { dismissDragY = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dismissDragY += dragAmount
                                    }
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageFile)
                            .crossfade(false)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY + if (scale <= 1.02f) dismissDragY else 0f
                            }
                    )
                }
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Error,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "图片不可用",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "该本地预览图可能已被移除",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            // 顶部浮动控制栏
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (scale > 1.04f) {
                        Text(
                            text = "当前缩放 ${(scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                if (scale > 1.05f) {
                    Surface(
                        onClick = resetTransform,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.20f),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "还原缩放",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "还原",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭大图",
                        tint = Color.White
                    )
                }
            }

            if (scale <= 1.02f) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 26.dp)
                ) {
                    Text(
                        text = "双指捏合缩放 · 双击放大 · 下滑关闭",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * 底部悬浮多路厨房计时条：
 * 到点呈橙红渐变脉动胶囊带「+1分」「知道了」，运行中带进度微环与暂停/继续
 */
@Composable
fun FloatingTimerDock(
    timerEngine: KitchenTimerEngine,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timers by timerEngine.timers.collectAsState()
    val orderedTimers = remember(timers) {
        timers.filter { it.isFinished } + timers.filter { !it.isFinished }
    }
    val hasFinished = remember(timers) { timers.any { it.isFinished } }

    AnimatedVisibility(
        visible = orderedTimers.isNotEmpty(),
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .shadow(elevation = 10.dp, shape = RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = KitchenTheme.colors.cardSurface.copy(alpha = 0.96f),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (hasFinished) {
                    KitchenTheme.colors.warmOrange.copy(alpha = 0.55f)
                } else {
                    KitchenTheme.colors.cardBorder
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                orderedTimers.forEach { timer ->
                    if (timer.isFinished) {
                        FinishedTimerPill(
                            timer = timer,
                            onAddMinute = { timerEngine.addOneMinute(timer.id) },
                            onDismiss = { timerEngine.dismissTimer(timer.id) }
                        )
                    } else {
                        ActiveTimerPill(
                            timer = timer,
                            onTogglePause = { timerEngine.togglePause(timer.id) },
                            onOpenSheet = onOpenSheet
                        )
                    }
                }

                // 管理入口圆形按钮（48dp 触控热区）
                Surface(
                    onClick = onOpenSheet,
                    shape = CircleShape,
                    color = KitchenTheme.colors.warmOrange.copy(alpha = 0.14f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "管理计时器",
                            tint = KitchenTheme.colors.warmOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "管理",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.warmOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedTimerPill(
    timer: KitchenTimer,
    onAddMinute: () -> Unit,
    onDismiss: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "timer_finished_pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timer_pulse_scale"
    )

    Row(
        modifier = Modifier
            .scale(pulseScale)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFFF5472E), Color(0xFFFA851E))
                )
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.widthIn(max = 120.dp)) {
            Text(
                text = timer.title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "时间到！",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
        Surface(
            onClick = onAddMinute,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.24f)
        ) {
            Text(
                text = "+1分",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
            )
        }
        Surface(
            onClick = onDismiss,
            shape = CircleShape,
            color = Color.White
        ) {
            Text(
                text = "知道了",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFD9381E),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ActiveTimerPill(
    timer: KitchenTimer,
    onTogglePause: () -> Unit,
    onOpenSheet: () -> Unit
) {
    val accent = if (timer.isPaused) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(KitchenTheme.colors.subtleFill)
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenSheet),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimerMiniRing(
                progress = timer.progress,
                isPaused = timer.isPaused,
                isFinished = false,
                size = 32.dp,
                strokeWidth = 3.5.dp
            )
            Column(modifier = Modifier.widthIn(max = 104.dp)) {
                Text(
                    text = timer.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = KitchenTheme.colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timer.formattedRemaining,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (timer.isPaused) KitchenTheme.colors.secondaryText else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        IconButton(
            onClick = onTogglePause,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
        ) {
            Icon(
                imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = if (timer.isPaused) "继续计时" else "暂停计时",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TimerMiniRing(
    progress: Float,
    isPaused: Boolean,
    isFinished: Boolean,
    size: Dp,
    strokeWidth: Dp
) {
    val accent = when {
        isFinished -> KitchenTheme.colors.coralRed
        isPaused -> KitchenTheme.colors.secondaryText
        else -> KitchenTheme.colors.warmOrange
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = accent.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val sweep = if (isFinished) 360f else 360f * progress.coerceIn(0.02f, 1f)
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = when {
                isFinished -> Icons.Rounded.NotificationsActive
                isPaused -> Icons.Rounded.Pause
                else -> Icons.Rounded.Timer
            },
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

/**
 * 完整多路厨房计时管理弹窗：1/3/5/10/15/30 分钟快捷按钮 + 自定义标签/分秒创建 + 活跃列表
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenTimerSheet(
    timerEngine: KitchenTimerEngine,
    onDismiss: () -> Unit
) {
    val timers by timerEngine.timers.collectAsState()
    val orderedTimers = remember(timers) {
        timers.filter { it.isFinished } + timers.filter { !it.isFinished }
    }
    val hasFinished = remember(timers) { timers.any { it.isFinished } }

    var customTitle by remember { mutableStateOf("") }
    var selectedMinutes by remember { mutableIntStateOf(5) }
    var selectedSeconds by remember { mutableIntStateOf(0) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KitchenTheme.colors.groupedBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasFinished) {
                    TextButton(onClick = { timerEngine.stopAllAlarms() }) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = KitchenTheme.colors.warmOrange
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("静音提醒", color = KitchenTheme.colors.warmOrange)
                    }
                } else {
                    Spacer(modifier = Modifier.width(64.dp))
                }

                Text(
                    text = "厨房计时器",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                TextButton(onClick = onDismiss) {
                    Text("完成", fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 活跃列表
                if (orderedTimers.isEmpty()) {
                    KitchenCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KitchenTheme.colors.warmOrange.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = KitchenTheme.colors.warmOrange,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "当前没有运行中的计时器",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "支持多路同时计时，并同步状态栏与焦点通知实时倒计时",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "进行中的计时（${orderedTimers.size}）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    orderedTimers.forEach { timer ->
                        TimerDetailCard(
                            timer = timer,
                            onTogglePause = { timerEngine.togglePause(timer.id) },
                            onAddMinute = { timerEngine.addOneMinute(timer.id) },
                            onReset = { timerEngine.resetTimer(timer.id) },
                            onDismiss = { timerEngine.dismissTimer(timer.id) }
                        )
                    }
                }

                // 一键快捷预设（1/3/5/10/15/30 分钟）
                QuickTimerPresetCard(
                    onStartPreset = { title, minutes ->
                        timerEngine.startTimer(title = title, seconds = minutes * 60)
                    }
                )

                // 自定义计时创建卡
                KitchenCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = KitchenTheme.colors.warmOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "自定义计时",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        placeholder = { Text("计时标签（可选，如：炖牛腩、蒸蛋）") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DurationStepperBox(
                            label = "分钟",
                            value = selectedMinutes,
                            onDecrement = { selectedMinutes = (selectedMinutes - 1).coerceAtLeast(0) },
                            onIncrement = { selectedMinutes = (selectedMinutes + 1).coerceAtMost(180) },
                            modifier = Modifier.weight(1f)
                        )
                        DurationStepperBox(
                            label = "秒",
                            value = selectedSeconds,
                            onDecrement = {
                                selectedSeconds = if (selectedSeconds >= 10) selectedSeconds - 10 else 0
                            },
                            onIncrement = {
                                selectedSeconds = if (selectedSeconds <= 45) selectedSeconds + 10 else 59
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val totalSec = selectedMinutes * 60 + selectedSeconds
                    Button(
                        onClick = {
                            if (totalSec > 0) {
                                val label = customTitle.trim()
                                val finalTitle = label.ifEmpty {
                                    "厨房计时 · ${formatSimpleDuration(totalSec)}"
                                }
                                timerEngine.startTimer(title = finalTitle, seconds = totalSec)
                                customTitle = ""
                            }
                        },
                        enabled = totalSec > 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KitchenTheme.colors.warmOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("开始计时", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun QuickTimerPresetCard(
    onStartPreset: (title: String, minutes: Int) -> Unit
) {
    val presets = remember {
        listOf(
            Triple(1, "快炒", Color(0xFFE5444E)),
            Triple(3, "焯水", Color(0xFF199B9B)),
            Triple(5, "焖煮", Color(0xFFFF7A21)),
            Triple(10, "腌制", Color(0xFF24A45B)),
            Triple(15, "清蒸", Color(0xFF5A5CE6)),
            Triple(30, "慢炖", Color(0xFF8C4DE8))
        )
    }

    KitchenCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = KitchenTheme.colors.warmOrange,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "一键快捷计时",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        presets.chunked(3).forEachIndexed { rowIdx, rowItems ->
            if (rowIdx > 0) Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (minutes, hint, accent) ->
                    Surface(
                        onClick = { onStartPreset("$hint · ${minutes}分钟", minutes) },
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${minutes} 分钟",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationStepperBox(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = KitchenTheme.colors.subtleFill
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = KitchenTheme.colors.secondaryText
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(44.dp)) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = "减少$label")
                }
                Text(
                    text = String.format(Locale.US, "%02d", value),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = onIncrement, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "增加$label",
                        tint = KitchenTheme.colors.warmOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerDetailCard(
    timer: KitchenTimer,
    onTogglePause: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val statusText = when {
        timer.isFinished -> "已到点"
        timer.isPaused -> "已暂停"
        else -> "计时中"
    }
    val statusColor = when {
        timer.isFinished -> KitchenTheme.colors.coralRed
        timer.isPaused -> KitchenTheme.colors.secondaryText
        else -> KitchenTheme.colors.warmOrange
    }

    KitchenCard(
        borderColor = if (timer.isFinished) KitchenTheme.colors.coralRed.copy(alpha = 0.55f) else KitchenTheme.colors.cardBorder
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TimerMiniRing(
                progress = if (timer.isFinished) 0f else timer.progress,
                isPaused = timer.isPaused,
                isFinished = timer.isFinished,
                size = 50.dp,
                strokeWidth = 5.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = timer.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = if (timer.isFinished) "00:00 · 时间到！" else timer.formattedRemaining,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (timer.isFinished) KitchenTheme.colors.coralRed else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (timer.isFinished) {
                Surface(
                    onClick = onAddMinute,
                    shape = RoundedCornerShape(13.dp),
                    color = KitchenTheme.colors.warmOrange.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = null,
                            tint = KitchenTheme.colors.warmOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+1 分钟",
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.warmOrange
                        )
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(13.dp),
                    color = KitchenTheme.colors.coralRed,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("知道了", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {
                val toggleColor = if (timer.isPaused) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange
                Surface(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(13.dp),
                    color = toggleColor,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (timer.isPaused) "继续" else "暂停",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    onClick = onAddMinute,
                    shape = RoundedCornerShape(13.dp),
                    color = KitchenTheme.colors.warmOrange.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+1分",
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.warmOrange
                        )
                    }
                }

                IconButton(
                    onClick = onReset,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(KitchenTheme.colors.subtleFill)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "重置计时",
                        tint = KitchenTheme.colors.secondaryText
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(KitchenTheme.colors.coralRed.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除计时",
                        tint = KitchenTheme.colors.coralRed
                    )
                }
            }
        }
    }
}

/**
 * 全局轻提示与做菜一键撤销浮条
 */
@Composable
fun ToastUndoBanner(
    message: String?,
    undoLogId: String?,
    onUndo: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .shadow(elevation = 10.dp, shape = CircleShape),
            shape = CircleShape,
            color = KitchenTheme.colors.cardSurface,
            border = BorderStroke(1.dp, KitchenTheme.colors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = KitchenTheme.colors.freshGreen,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!undoLogId.isNullOrBlank()) {
                    Surface(
                        onClick = { onUndo(undoLogId) },
                        shape = CircleShape,
                        color = KitchenTheme.colors.warmOrange.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "撤销",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.warmOrange,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭提示",
                        tint = KitchenTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun formatSimpleDuration(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return when {
        m > 0 && s > 0 -> "${m}分${s}秒"
        m > 0 -> "${m}分钟"
        else -> "${s}秒"
    }
}

/**
 * 结合权威保质期词库智能查找或创建食材档案：
 * - 精确同名或真同义词（如 番茄 == 西红柿）复用已有档案并按需更新实拍图；
 * - 同类参考词或新菜名则保留用户原名，并自动套用权威默认分类、单位、保质期与储存贴士。
 */
fun resolveOrCreateIngredientUsingCatalog(
    repository: KitchenRepository,
    rawName: String,
    imageFilename: String? = null,
    overrideShelfLifeDays: Int? = null
): Ingredient {
    val trimmed = rawName.trim()
    val lookup = VegetableShelfLifeCatalog.lookupDetailed(trimmed)
    val entry = lookup?.entry
    val existingIngredients = repository.state.value.ingredients

    val matched = existingIngredients.firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
        ?: if (lookup != null && lookup.isCanonicalSynonym) {
            existingIngredients.firstOrNull { it.name == lookup.entry.name }
        } else {
            null
        }

    if (matched != null) {
        if (!imageFilename.isNullOrBlank() && matched.imageFilename != imageFilename) {
            return repository.upsertIngredient(matched.copy(imageFilename = imageFilename))
        }
        return matched
    }

    return repository.findOrCreateIngredient(
        name = trimmed,
        emoji = entry?.emoji ?: "🥬",
        category = entry?.category ?: IngredientCategory.LEAFY_GREEN,
        unit = entry?.defaultUnit ?: "份",
        defaultShelfLifeDays = maxOf(1, overrideShelfLifeDays ?: entry?.defaultShelfLifeDays ?: 4),
        imageFilename = imageFilename,
        notes = entry?.storageTip ?: ""
    )
}

