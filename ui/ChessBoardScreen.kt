package com.chessgemini.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessgemini.bubble.BubbleService
import com.chessgemini.engine.EngineBridge
import com.chessgemini.model.Move
import com.chessgemini.model.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class BoardState(
    val grid: List<List<Char>>,
    val whiteToMove: Boolean
)

private val START_GRID = listOf(
    listOf('r', 'n', 'b', 'q', 'k', 'b', 'n', 'r'),
    listOf('p', 'p', 'p', 'p', 'p', 'p', 'p', 'p'),
    List(8) { '.' },
    List(8) { '.' },
    List(8) { '.' },
    List(8) { '.' },
    listOf('P', 'P', 'P', 'P', 'P', 'P', 'P', 'P'),
    listOf('R', 'N', 'B', 'Q', 'K', 'B', 'N', 'R')
)

private val GLYPHS = mapOf(
    'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
    'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
)

private fun parseFenPlacement(fenInput: String): BoardState? {
    val parts = fenInput.trim().split(Regex("\\s+"))
    if (parts.isEmpty()) return null
    val ranks = parts[0].split("/")
    if (ranks.size != 8) return null

    val grid = ranks.map { rank ->
        val row = mutableListOf<Char>()
        for (ch in rank) {
            if (ch in '1'..'8') repeat(ch - '0') { row.add('.') }
            else if (ch in "KQRBNPkqrbnp") row.add(ch)
            else return null
        }
        if (row.size != 8) return null
        row
    }
    val whiteTurn = parts.getOrNull(1) != "b"
    return BoardState(grid, whiteTurn)
}

@Composable
fun ChessBoardScreen() {
    val context = LocalContext.current
    val activity = context as? Activity

    val history = remember { mutableStateListOf(BoardState(START_GRID, true)) }
    val current = history.last()

    var flipped by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Square?>(null) }
    var hint by remember { mutableStateOf<Move?>(null) }
    var showFenDialog by remember { mutableStateOf(false) }
    var fenText by remember { mutableStateOf("") }

    LaunchedEffect(current) {
        hint = withContext(Dispatchers.Default) {
            EngineBridge.bestMove(current.grid, current.whiteToMove, depth = 3)
        }
    }

    fun applyMove(from: Square, to: Square) {
        val next = current.grid.map { it.toMutableList() }
        val piece = next[from.row][from.col]
        if (piece == '.') return
        next[to.row][to.col] = piece
        next[from.row][from.col] = '.'
        history.add(BoardState(next, !current.whiteToMove))
        selected = null
    }

    fun startBubbleAndMinimize() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
            return
        }
        val svc = Intent(context, BubbleService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(svc)
        } else {
            context.startService(svc)
        }
        activity?.moveTaskToBack(true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141414))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (current.whiteToMove) "Sıra: Beyaz" else "Sıra: Siyah",
                color = Color.White,
                fontSize = 16.sp
            )
            Button(onClick = { startBubbleAndMinimize() }) {
                Text("Balona Küçült")
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(Modifier.fillMaxSize()) {
                for (vr in 0..7) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        for (vc in 0..7) {
                            val r = if (flipped) 7 - vr else vr
                            val c = if (flipped) 7 - vc else vc
                            val sq = Square(r, c)
                            val piece = current.grid[r][c]
                            val bg = when {
                                selected == sq -> Color(0xFF388E3C)
                                (r + c) % 2 == 0 -> Color(0xFFEEEED2)
                                else -> Color(0xFF769656)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(bg)
                                    .clickable {
                                        val cur = selected
                                        if (cur == null) {
                                            if (piece != '.') selected = sq
                                        } else if (cur == sq) {
                                            selected = null
                                        } else {
                                            applyMove(cur, sq)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(GLYPHS[piece] ?: "", fontSize = 28.sp, color = Color.Black)
                            }
                        }
                    }
                }
            }

            hint?.let { m ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width / 8f
                    val ch = size.height / 8f
                    val fCol = if (flipped) 7 - m.from.col else m.from.col
                    val fRow = if (flipped) 7 - m.from.row else m.from.row
                    val tCol = if (flipped) 7 - m.to.col else m.to.col
                    val tRow = if (flipped) 7 - m.to.row else m.to.row

                    val start = Offset((fCol + 0.5f) * cw, (fRow + 0.5f) * ch)
                    val end = Offset((tCol + 0.5f) * cw, (tRow + 0.5f) * ch)
                    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                    val head = size.minDimension * 0.07f

                    drawLine(Color(0xCC00E676), start, end, strokeWidth = size.minDimension * 0.03f, cap = StrokeCap.Round)
                    val p1 = Offset((end.x - head * cos(angle - 0.55)).toFloat(), (end.y - head * sin(angle - 0.55)).toFloat())
                    val p2 = Offset((end.x - head * cos(angle + 0.55)).toFloat(), (end.y - head * sin(angle + 0.55)).toFloat())
                    val arrow = Path().apply {
                        moveTo(end.x, end.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        close()
                    }
                    drawPath(arrow, Color(0xCC00E676))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (history.size > 1) history.removeAt(history.lastIndex) }) {
                Text("Geri Al")
            }
            Button(onClick = { flipped = !flipped }) {
                Text("Çevir")
            }
            Button(onClick = { showFenDialog = true }) {
                Text("FEN")
            }
            Button(onClick = {
                history.clear()
                history.add(BoardState(START_GRID, true))
                selected = null
            }) {
                Text("Sıfırla")
            }
        }
    }

    if (showFenDialog) {
        AlertDialog(
            onDismissRequest = { showFenDialog = false },
            title = { Text("FEN Yapıştır") },
            text = {
                OutlinedTextField(
                    value = fenText,
                    onValueChange = { fenText = it },
                    singleLine = true,
                    placeholder = { Text("rnbqkbnr/pppppppp/... w - - 0 1") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    parseFenPlacement(fenText)?.let { parsed ->
                        history.clear()
                        history.add(parsed)
                        selected = null
                    }
                    showFenDialog = false
                }) { Text("Yükle") }
            },
            dismissButton = {
                TextButton(onClick = { showFenDialog = false }) { Text("İptal") }
            }
        )
    }
}
