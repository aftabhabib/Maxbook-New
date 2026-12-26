package com.nexbook.business.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.ui.components.NexbookCompactBrandBadge
import kotlinx.coroutines.launch

private object ProductTourPalette {
    val PrimaryRed = Color(0xFFF20D24)
    val SecondaryRed = Color(0xFFFF3045)
    val Background = Color(0xFF100708)
    val Surface = Color(0xFF211416)
    val ElevatedSurface = Color(0xFF321C20)
    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFD6C9CC)
    val Border = Color(0xFF55353A)
    val Success = Color(0xFF20C997)
}

enum class ProductTourFeature(
    val badgeNumber: String,
    val title: String,
    val description: String,
    val pillLabel: String,
    val previewMetricTitle: String,
    val previewMetricValue: String,
    val icon: ImageVector
) {
    MULTI_COMPANY(
        badgeNumber = "01",
        title = "Multi-Company Books",
        description = "Run separate businesses with independent Charts of Accounts, currencies, warehouses, and POS registers.",
        pillLabel = "Multi-Entity ERP",
        previewMetricTitle = "Active Books & Warehouses",
        previewMetricValue = "Isolated • Multi-Currency",
        icon = Icons.Filled.Business
    ),
    DOUBLE_ENTRY_VOUCHERS(
        badgeNumber = "02",
        title = "Double-Entry Vouchers",
        description = "Create Sales, Purchases, Receipts, Payments, Transfers, Journals, Quotations, and Stock Adjustments — balanced automatically.",
        pillLabel = "Auto-Balanced Ledger",
        previewMetricTitle = "Trial Balance Precision",
        previewMetricValue = "Dr = Cr Verified",
        icon = Icons.AutoMirrored.Filled.ReceiptLong
    ),
    POS_TERMINAL(
        badgeNumber = "03",
        title = "Point of Sale Terminal",
        description = "Open shifts, scan barcodes with CameraX + ML Kit, split tenders across Cash/Card/Bank/Credit, and print A4/80mm/58mm receipts.",
        pillLabel = "Fast Retail Checkout",
        previewMetricTitle = "Barcode + Split Tenders",
        previewMetricValue = "A4 • 80mm • 58mm",
        icon = Icons.Filled.PointOfSale
    ),
    REPORTS_PDF_WHATSAPP(
        badgeNumber = "04",
        title = "Reports, PDFs & WhatsApp",
        description = "Inspect 21 real-time financial and stock reports, export branded PDFs, and share customized WhatsApp summaries.",
        pillLabel = "21 Live Statements",
        previewMetricTitle = "Export & Statement Share",
        previewMetricValue = "Branded PDF + Templates",
        icon = Icons.Filled.Assessment
    )
}

@Composable
fun ProductTourScreen(
    onBack: () -> Unit,
    onFinishTour: () -> Unit,
    onExploreLater: () -> Unit = onBack,
    onOpenFeature: (ProductTourFeature) -> Unit = {}
) {
    BackHandler { onBack() }

    val features = ProductTourFeature.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { features.size })
    val scope = rememberCoroutineScope()
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProductTourPalette.Background)
            .drawBehind {
                // Controlled top crimson glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ProductTourPalette.PrimaryRed.copy(alpha = 0.24f),
                            ProductTourPalette.PrimaryRed.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.14f)
                )
                // Bottom-left subtle ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ProductTourPalette.SecondaryRed.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.82f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.1f, size.height * 0.82f)
                )
                // Decorative flowing red ribbons
                val wave1 = Path().apply {
                    moveTo(-40f, size.height * 0.22f)
                    cubicTo(
                        size.width * 0.30f, size.height * 0.12f,
                        size.width * 0.68f, size.height * 0.32f,
                        size.width + 40f, size.height * 0.18f
                    )
                }
                drawPath(
                    path = wave1,
                    color = ProductTourPalette.PrimaryRed.copy(alpha = 0.22f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                val wave2 = Path().apply {
                    moveTo(-40f, size.height * 0.27f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.35f,
                        size.width * 0.72f, size.height * 0.16f,
                        size.width + 40f, size.height * 0.26f
                    )
                }
                drawPath(
                    path = wave2,
                    color = ProductTourPalette.SecondaryRed.copy(alpha = 0.12f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("product_tour_screen")
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            val isWide = maxWidth >= 720.dp
            val containerMaxWidth = if (isWide) 1040.dp else 580.dp

            Column(
                modifier = Modifier
                    .widthIn(max = containerMaxWidth)
                    .fillMaxSize()
            ) {
                ProductTourHeader(
                    onBack = onBack,
                    onSkip = onFinishTour
                )

                if (isWide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 16.dp)
                        ) {
                            AnimatedVisibility(
                                visible = contentVisible,
                                enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 6 }
                            ) {
                                ProductTourHero(
                                    features = features,
                                    pagerState = pagerState,
                                    onExploreActiveFeature = { onOpenFeature(features[pagerState.currentPage]) }
                                )
                            }
                            TourProgressIndicator(
                                totalCount = features.size,
                                currentIndex = pagerState.currentPage,
                                onSelectIndex = { idx ->
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                            )
                            CompleteTourButton(onClick = onFinishTour)
                            ExploreLaterButton(onClick = onExploreLater)
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1.05f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 20.dp)
                        ) {
                            features.forEachIndexed { index, feature ->
                                AnimatedVisibility(
                                    visible = contentVisible,
                                    enter = fadeIn(tween(220, delayMillis = 60 + index * 45)) +
                                        slideInVertically(tween(220, delayMillis = 60 + index * 45)) { it / 4 }
                                ) {
                                    FeatureCard(
                                        feature = feature,
                                        highlighted = pagerState.currentPage == index,
                                        onClick = {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                            onOpenFeature(feature)
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = contentVisible,
                            enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 6 }
                        ) {
                            ProductTourHero(
                                features = features,
                                pagerState = pagerState,
                                onExploreActiveFeature = { onOpenFeature(features[pagerState.currentPage]) }
                            )
                        }

                        TourProgressIndicator(
                            totalCount = features.size,
                            currentIndex = pagerState.currentPage,
                            onSelectIndex = { idx ->
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            features.forEachIndexed { index, feature ->
                                AnimatedVisibility(
                                    visible = contentVisible,
                                    enter = fadeIn(tween(220, delayMillis = 60 + index * 45)) +
                                        slideInVertically(tween(220, delayMillis = 60 + index * 45)) { it / 4 }
                                ) {
                                    FeatureCard(
                                        feature = feature,
                                        highlighted = pagerState.currentPage == index,
                                        onClick = {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                            onOpenFeature(feature)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        CompleteTourButton(onClick = onFinishTour)
                        ExploreLaterButton(onClick = onExploreLater)
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ProductTourHeader(
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = ProductTourPalette.ElevatedSurface.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, ProductTourPalette.Border),
            modifier = Modifier
                .size(48.dp)
                .testTag("tour_back")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ProductTourPalette.PrimaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexbookCompactBrandBadge(size = 28.dp)
                Text(
                    text = "MAXBOOK",
                    color = ProductTourPalette.PrimaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp,
                    maxLines = 1
                )
            }
            Text(
                text = "Next-generation business software.",
                color = ProductTourPalette.SecondaryText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onSkip,
            shape = RoundedCornerShape(50),
            color = ProductTourPalette.ElevatedSurface.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, ProductTourPalette.Border),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("tour_skip_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Skip",
                    color = ProductTourPalette.SecondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ProductTourHero(
    features: List<ProductTourFeature>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onExploreActiveFeature: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tour_hero_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_float_offset"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = ProductTourPalette.PrimaryText)) {
                    append("Product\n")
                }
                withStyle(SpanStyle(color = ProductTourPalette.PrimaryRed)) {
                    append("Tour")
                }
            },
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )

        Text(
            text = "Discover powerful features to grow your business.",
            color = ProductTourPalette.SecondaryText,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )

        // Swipable interactive dashboard preview showcase
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tour_hero_pager")
        ) { page ->
            val feat = features[page]
            Surface(
                onClick = onExploreActiveFeature,
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, ProductTourPalette.Border),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                ProductTourPalette.ElevatedSurface.copy(alpha = 0.92f),
                                ProductTourPalette.Surface.copy(alpha = 0.96f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = ProductTourPalette.PrimaryRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ProductTourPalette.PrimaryRed.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${feat.badgeNumber} • ${feat.pillLabel}",
                                color = ProductTourPalette.SecondaryRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = ProductTourPalette.Success.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = ProductTourPalette.Success,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Live ERP",
                                    color = ProductTourPalette.Success,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Mini Business Dashboard Illustration
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ProductTourPalette.Background.copy(alpha = 0.72f))
                            .border(1.dp, ProductTourPalette.Border.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = feat.previewMetricTitle,
                                    color = ProductTourPalette.SecondaryText,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = feat.previewMetricValue,
                                    color = ProductTourPalette.PrimaryText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                MiniDashboardBars(activeStage = page)
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(78.dp, 64.dp)
                                    .graphicsLayer { translationY = floatOffset }
                            ) {
                                DashboardSparklineArt(stage = page)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDashboardBars(activeStage: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val barFractions = when (activeStage) {
            0 -> listOf(0.85f, 0.55f, 0.72f)
            1 -> listOf(0.75f, 0.75f, 0.90f)
            2 -> listOf(0.95f, 0.68f, 0.82f)
            else -> listOf(0.65f, 0.88f, 0.96f)
        }
        barFractions.forEachIndexed { idx, frac ->
            val color = when (idx) {
                0 -> ProductTourPalette.PrimaryRed
                1 -> ProductTourPalette.Success
                else -> ProductTourPalette.SecondaryRed
            }
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ProductTourPalette.Border.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun DashboardSparklineArt(stage: Int) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val points = when (stage) {
            0 -> listOf(0.78f, 0.62f, 0.68f, 0.40f, 0.46f, 0.20f)
            1 -> listOf(0.72f, 0.52f, 0.52f, 0.34f, 0.34f, 0.16f)
            2 -> listOf(0.84f, 0.58f, 0.35f, 0.44f, 0.24f, 0.14f)
            else -> listOf(0.80f, 0.66f, 0.48f, 0.30f, 0.24f, 0.12f)
        }
        val stepX = w / (points.size - 1)
        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { i, yRatio ->
            val x = i * stepX
            val y = h * yRatio
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    ProductTourPalette.PrimaryRed.copy(alpha = 0.38f),
                    Color.Transparent
                )
            )
        )
        drawPath(
            path = linePath,
            color = ProductTourPalette.SecondaryRed,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastX = w
        val lastY = h * points.last()
        drawCircle(
            color = ProductTourPalette.PrimaryRed,
            radius = 5.dp.toPx(),
            center = Offset(lastX - 3.dp.toPx(), lastY)
        )
        drawCircle(
            color = ProductTourPalette.PrimaryText,
            radius = 2.5.dp.toPx(),
            center = Offset(lastX - 3.dp.toPx(), lastY)
        )
    }
}

@Composable
fun FeatureCard(
    feature: ProductTourFeature,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "feature_card_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) ProductTourPalette.PrimaryRed.copy(alpha = 0.85f) else ProductTourPalette.Border,
        animationSpec = tween(220),
        label = "feature_card_border"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(if (highlighted) 1.3.dp else 1.dp, borderColor),
        shadowElevation = if (highlighted) 8.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        ProductTourPalette.ElevatedSurface.copy(alpha = if (highlighted) 0.94f else 0.78f),
                        ProductTourPalette.Surface.copy(alpha = 0.92f)
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ProductTourPalette.SecondaryRed),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Feature ${feature.badgeNumber}: ${feature.title}. ${feature.description}. Open module."
            }
            .testTag("tour_feature_card_${feature.badgeNumber}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // 3D-style feature illustration tile
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                ProductTourPalette.SecondaryRed.copy(alpha = 0.28f),
                                ProductTourPalette.Background.copy(alpha = 0.90f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                ProductTourPalette.SecondaryRed.copy(alpha = 0.65f),
                                ProductTourPalette.Border
                            )
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(CircleShape)
                        .background(ProductTourPalette.PrimaryRed.copy(alpha = 0.20f))
                )
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = ProductTourPalette.PrimaryText,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(ProductTourPalette.PrimaryRed)
                    ) {
                        Text(
                            text = feature.badgeNumber,
                            color = ProductTourPalette.PrimaryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = feature.title,
                        color = ProductTourPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Text(
                    text = feature.description,
                    color = ProductTourPalette.SecondaryText,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }

            // Accessible circular arrow action target
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (highlighted) ProductTourPalette.PrimaryRed
                            else ProductTourPalette.ElevatedSurface
                        )
                        .border(1.dp, ProductTourPalette.Border, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Explore ${feature.title}",
                        tint = ProductTourPalette.PrimaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TourProgressIndicator(
    totalCount: Int,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tour_progress_indicator")
    ) {
        repeat(totalCount) { index ->
            val selected = index == currentIndex
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = tween(220),
                label = "indicator_width"
            )
            val color by animateColorAsState(
                targetValue = if (selected) ProductTourPalette.PrimaryRed else ProductTourPalette.Border,
                animationSpec = tween(220),
                label = "indicator_color"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .sizeIn(minWidth = 36.dp, minHeight = 48.dp)
                    .clickable(
                        role = Role.Tab,
                        onClick = { onSelectIndex(index) }
                    )
                    .semantics {
                        contentDescription = "Tour step ${index + 1} of $totalCount"
                    }
                    .testTag("tour_indicator_$index")
            ) {
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun CompleteTourButton(
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "complete_btn_scale"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        ProductTourPalette.SecondaryRed,
                        ProductTourPalette.PrimaryRed
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ProductTourPalette.PrimaryText),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("finish_tour_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = ProductTourPalette.PrimaryText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Complete Tour",
                color = ProductTourPalette.PrimaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = ProductTourPalette.PrimaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ExploreLaterButton(
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalDivider(
            color = ProductTourPalette.Border,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("explore_later_button")
        ) {
            Text(
                text = "Explore Later",
                color = ProductTourPalette.SecondaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        HorizontalDivider(
            color = ProductTourPalette.Border,
            modifier = Modifier.weight(1f)
        )
    }
}
