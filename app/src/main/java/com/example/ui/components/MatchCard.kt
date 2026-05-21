package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchEntity
import com.example.ui.theme.*

@Composable
fun MatchCard(
    match: MatchEntity,
    flagEngine: (String) -> String,
    isAdminMode: Boolean,
    onPlayClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val isLive = match.status.uppercase() == "LIVE" // Declared at top level for all-access scope

    val infiniteTransition = rememberInfiniteTransition(label = "BlinkingDot")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AlphaPulsing"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SportsXSurface),
        shape = RoundedCornerShape(28.dp), // Exact rounded-[28px] matching Design HTML
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_card_${match.id}")
            .border(1.dp, ColorsBorderSecure, RoundedCornerShape(28.dp))
            .clickable(onClick = onPlayClick)
    ) {
        Column(
            modifier = Modifier.padding(20.dp) // Generous padding for high density alignment
        ) {
            // Header Row: Status Badge and League name
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Status tag
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = if (isLive) ColorLiveBadgeBg else ColorsBorderSecure,
                            shape = CircleShape
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isLive && match.isBlinking) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(alphaAnim)
                                .background(Color(0xFFBA1A1A), shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isLive) "LIVE MATCH" else match.status.uppercase(),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        color = if (isLive) ColorLiveBadgeText else SportsXTextSecondary,
                        letterSpacing = 0.5.sp
                    )
                }

                // League info with sports category indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (match.category.equals("Cricket", ignoreCase = true)) {
                            Icons.Default.SportsCricket
                        } else {
                            Icons.Default.SportsSoccer
                        },
                        contentDescription = "Sport Category Icon",
                        tint = SportsXPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = match.leagueName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SportsXTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Body Section: Stacked layout with central VS and monospace scoreboard indicators
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Team A Circle Frame
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp) // Modern 56dp circle icon frame
                            .clip(CircleShape)
                            .background(SportsXBackground)
                            .border(2.dp, ColorsBorderSecure, CircleShape)
                    ) {
                        Text(
                            text = flagEngine(match.teamACountryCode),
                            fontSize = 30.sp,
                            modifier = Modifier.testTag("flag_team_a_${match.id}")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = match.teamA,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = match.teamACountryCode.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SportsXTextSecondary,
                        letterSpacing = 0.5.sp
                    )
                }

                // Middle area: Styled heavy-weight italic VS with OVR / ScoreState pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text(
                        text = "VS",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = SportsXPrimary,
                        letterSpacing = (-1).sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Score summary in a gorgeous monospace pill
                    Box(
                        modifier = Modifier
                            .background(ColorsBorderSecure, shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (match.scoreState.isNotEmpty()) match.scoreState.uppercase() else "N/A",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = SportsXTextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("score_state_${match.id}")
                        )
                    }
                }

                // Team B Circle Frame
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(SportsXBackground)
                            .border(2.dp, ColorsBorderSecure, CircleShape)
                    ) {
                        Text(
                            text = flagEngine(match.teamBCountryCode),
                            fontSize = 30.sp,
                            modifier = Modifier.testTag("flag_team_b_${match.id}")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = match.teamB,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = match.teamBCountryCode.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SportsXTextSecondary,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dashed Divider separating stats and controls
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
            ) {
                drawLine(
                    color = ColorsBorderSecure,
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Score and Category details layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SCORE / STATE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextSecondary,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (match.scoreState.isNotEmpty()) match.scoreState else "No Score Yet",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextPrimary
                    )
                }

                // Vertical Divider line match vertical bar
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(ColorsBorderSecure)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SPORT TYPE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextSecondary,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = match.category,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer Section: Admin edits and Action Play Stream button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Admin Actions Block shown optionally
                if (isAdminMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier
                                .background(Color(0xFFE0F2FE), shape = RoundedCornerShape(12.dp))
                                .size(36.dp)
                                .testTag("edit_match_${match.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Coordinates",
                                tint = Color(0xFF0369A1),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .background(Color(0xFFFEE2E2), shape = RoundedCornerShape(12.dp))
                                .size(36.dp)
                                .testTag("delete_match_${match.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete coordinates",
                                tint = Color(0xFFB91C1C),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                // CTA Button: Stylish action layout with standard Material M3 touch constraints
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SportsXPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp), // Comfortable matching curves
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("play_stream_${match.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Watch Icon",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLive) "LIVE STREAM" else "WATCH MATCH",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}
