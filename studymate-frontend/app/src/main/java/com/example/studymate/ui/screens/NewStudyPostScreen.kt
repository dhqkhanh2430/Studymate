package com.example.studymate.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.ui.theme.StudyMateTheme

@Composable
fun NewStudyPostScreen(
    modifier: Modifier = Modifier,
    onCancelClick: () -> Unit = {},
    onSubmitClick: () -> Unit = {},
    onSaveDraftClick: () -> Unit = {},
    onSubjectClick: () -> Unit = {},
    onAddImageClick: () -> Unit = {},
    onRemoveImageClick: (Int) -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color(0xFFFAF8FC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            NewStudyPostHeader(
                onCancelClick = onCancelClick
            )

            UserPostProfileRow()

            SubjectSection(
                onSubjectClick = onSubjectClick
            )

            YourPostSection()

            ImagesSection(
                onAddImageClick = onAddImageClick,
                onRemoveImageClick = onRemoveImageClick
            )

            CommunityModerationBanner()

            ActionButtonsGroup(
                onSubmitClick = onSubmitClick,
                onSaveDraftClick = onSaveDraftClick
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun NewStudyPostHeader(
    modifier: Modifier = Modifier,
    onCancelClick: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "COMMUNITY",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8B1DF6),
            letterSpacing = 1.5.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "New study post",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Text(
                text = "Cancel",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8B1DF6),
                modifier = Modifier.clickable { onCancelClick() }
            )
        }
    }
}

@Composable
fun UserPostProfileRow(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFFE5E0D8)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2, h / 2)

                drawRect(color = Color(0xFFE8E1D7))

                drawCircle(
                    color = Color(0xFF4A5568),
                    radius = w * 0.28f,
                    center = Offset(center.x, h * 0.38f)
                )

                drawCircle(
                    color = Color(0xFFEDC9AF),
                    radius = w * 0.22f,
                    center = Offset(center.x, h * 0.44f)
                )

                drawCircle(
                    color = Color(0xFF2D3748),
                    radius = w * 0.24f,
                    center = Offset(center.x, h * 0.34f)
                )

                val bodyPath = Path().apply {
                    moveTo(w * 0.15f, h)
                    lineTo(w * 0.85f, h)
                    lineTo(w * 0.75f, h * 0.68f)
                    lineTo(w * 0.25f, h * 0.68f)
                    close()
                }
                drawPath(path = bodyPath, color = Color(0xFF6B46C1))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = "Hùng Nguyễn",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Posting to Community",
                fontSize = 14.sp,
                color = Color(0xFF6B7280)
            )
        }
    }
}

@Composable
fun SubjectSection(
    modifier: Modifier = Modifier,
    onSubjectClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Subject",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(Color(0xFFFAFAFC), shape = RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFFEFECEF), shape = RoundedCornerShape(14.dp))
                    .clickable { onSubjectClick() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_notebook),
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Data Structures",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1B1326),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = Color(0xFF6B7280),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun YourPostSection(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Your post",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Binary trees, finally clicked!",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Drawing the queue at each step made breadth-first search click for me. How do you remember the order?",
                fontSize = 15.sp,
                color = Color(0xFF374151),
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = Color(0xFFF3F0F7))
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Keep it kind & helpful",
                    fontSize = 13.sp,
                    color = Color(0xFF9CA3AF)
                )
                Text(
                    text = "142/500",
                    fontSize = 13.sp,
                    color = Color(0xFF9CA3AF)
                )
            }
        }
    }
}

@Composable
fun ImagesSection(
    modifier: Modifier = Modifier,
    onAddImageClick: () -> Unit = {},
    onRemoveImageClick: (Int) -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Images",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B1326)
                )
                Text(
                    text = "2/4",
                    fontSize = 14.sp,
                    color = Color(0xFF6B7280)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UploadedImageThumbnail(
                    type = ImageType.BINARY_TREE,
                    onRemove = { onRemoveImageClick(0) },
                    modifier = Modifier.weight(1f)
                )
                UploadedImageThumbnail(
                    type = ImageType.BFS_ALGORITHM,
                    onRemove = { onRemoveImageClick(1) },
                    modifier = Modifier.weight(1f)
                )
                AddImagePlaceholder(
                    onAddClick = onAddImageClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "3 images max",
                fontSize = 13.sp,
                color = Color(0xFF9CA3AF)
            )
        }
    }
}

enum class ImageType {
    BINARY_TREE,
    BFS_ALGORITHM
}

@Composable
fun UploadedImageThumbnail(
    type: ImageType,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .height(115.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFBF8F3))
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(color = Color(0xFFFBF8F3))

            for (i in 1..9) {
                val y = i * (h / 10f)
                drawLine(
                    color = Color(0xFFE5E7EB),
                    start = Offset(14.dp.toPx(), y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            for (i in 0..6) {
                val y = (i * 15.dp.toPx()) + 10.dp.toPx()
                drawCircle(
                    color = Color(0xFF6B7280),
                    radius = 2.dp.toPx(),
                    center = Offset(5.dp.toPx(), y)
                )
                drawCircle(
                    color = Color(0xFF9CA3AF),
                    radius = 3.dp.toPx(),
                    center = Offset(5.dp.toPx(), y),
                    style = Stroke(width = 1f)
                )
            }

            drawLine(
                color = Color(0xFFFCA5A5),
                start = Offset(14.dp.toPx(), 0f),
                end = Offset(14.dp.toPx(), h),
                strokeWidth = 1.5f
            )

            when (type) {
                ImageType.BINARY_TREE -> {
                    val root = Offset(w * 0.52f, h * 0.35f)
                    val leftChild = Offset(w * 0.32f, h * 0.58f)
                    val rightChild = Offset(w * 0.72f, h * 0.58f)

                    drawLine(
                        color = Color(0xFF2563EB),
                        start = root,
                        end = leftChild,
                        strokeWidth = 1.5f
                    )
                    drawLine(
                        color = Color(0xFF2563EB),
                        start = root,
                        end = rightChild,
                        strokeWidth = 1.5f
                    )

                    drawCircle(color = Color(0xFF93C5FD), radius = 6.dp.toPx(), center = root)
                    drawCircle(color = Color(0xFF2563EB), radius = 6.dp.toPx(), center = root, style = Stroke(width = 1f))
                    drawCircle(color = Color(0xFF93C5FD), radius = 5.dp.toPx(), center = leftChild)
                    drawCircle(color = Color(0xFF2563EB), radius = 5.dp.toPx(), center = leftChild, style = Stroke(width = 1f))
                    drawCircle(color = Color(0xFF93C5FD), radius = 5.dp.toPx(), center = rightChild)
                    drawCircle(color = Color(0xFF2563EB), radius = 5.dp.toPx(), center = rightChild, style = Stroke(width = 1f))

                    val node1 = Offset(w * 0.22f, h * 0.78f)
                    val node2 = Offset(w * 0.42f, h * 0.78f)
                    drawLine(color = Color(0xFF2563EB), start = leftChild, end = node1, strokeWidth = 1.2f)
                    drawLine(color = Color(0xFF2563EB), start = leftChild, end = node2, strokeWidth = 1.2f)
                    drawCircle(color = Color(0xFFBFDBFE), radius = 4.dp.toPx(), center = node1)
                    drawCircle(color = Color(0xFFBFDBFE), radius = 4.dp.toPx(), center = node2)
                }
                ImageType.BFS_ALGORITHM -> {
                    val startY = h * 0.42f
                    val boxW = 10.dp.toPx()
                    val boxH = 10.dp.toPx()

                    for (i in 0..4) {
                        val x = (20.dp.toPx()) + (i * 12.dp.toPx())
                        drawRoundRect(
                            color = Color(0xFF059669),
                            topLeft = Offset(x, startY),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(width = 1.2f)
                        )
                    }

                    val path = Path().apply {
                        moveTo(w * 0.25f, h * 0.7f)
                        lineTo(w * 0.48f, h * 0.7f)
                        lineTo(w * 0.58f, h * 0.82f)
                        lineTo(w * 0.8f, h * 0.82f)
                    }
                    drawPath(path = path, color = Color(0xFF4B5563), style = Stroke(width = 1.2f))
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(4.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xE61B1326))
                .clickable { onRemove() }
                .align(Alignment.TopEnd),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = Color.White,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

@Composable
fun AddImagePlaceholder(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .height(115.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFAFAFD))
            .clickable { onAddClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
            drawRoundRect(
                color = Color(0xFFD1D5DB),
                size = size,
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = stroke
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color(0xFF8B1DF6),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Add image",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8B1DF6)
            )
        }
    }
}

@Composable
fun CommunityModerationBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF2C1645)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Text(
                text = "THOUGHTFUL COMMUNITY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE9D5FF),
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Reviewed before going live",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Posts go to a moderation queue to keep StudyMate helpful and safe for everyone.",
                fontSize = 14.sp,
                color = Color(0xFFE2D9F3),
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun ActionButtonsGroup(
    modifier: Modifier = Modifier,
    onSubmitClick: () -> Unit = {},
    onSaveDraftClick: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSubmitClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8B1DF6),
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Submit for review",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        TextButton(
            onClick = onSaveDraftClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Save draft",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF8B1DF6)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAF8FC, heightDp = 1100)
@Composable
fun NewStudyPostScreenPreview() {
    StudyMateTheme {
        NewStudyPostScreen()
    }
}
