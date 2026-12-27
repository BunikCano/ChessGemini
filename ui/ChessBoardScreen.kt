package com.chessgemini.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessgemini.engine.EngineBridge
import com.chessgemini.model.Move
import com.chessgemini.model.Square
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val START_BOARD = listOf(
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

@Composable
fun ChessBoardScreen() {
    var board by remember { mutableStateOf(START_BOARD.map { it.toMutableList() }) }
    var whiteToMove by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Square?>(null) }
    var hint by remember { mutableStateOf<Move?>(null) }

    LaunchedEffect(board, whiteToMove) {
        hint = EngineBridge.bestMove(board, whiteToMove)
    }

    fun play(move: Move) {
        val next = board.map { it.toMutableList() }
        val piece = next[move.from.row][move.from.col]
        if (piece == '.') return
        next[move.to.row][move.to.col] = piece
        next[move.from.row][move.from.col] = '.'
        board = next
        whiteToMove = !whiteToMove
        selected = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141414))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (whiteToMove) "Sıra: Beyaz" else "Sıra: Siyah",
            color = Color.White,
            fontSize = 18.sp
        )
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(Modifier.fillMaxSize()) {
                for (r in 0..7) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0..7) {
                            val sq = Square(r, c)
                            val piece = board[r][c]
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
                                            play(Move(cur, sq))
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(GLYPHS[piece] ?: "", fontSize = 30.sp, color = Color.Black)
                            }
                        }
                    }
                }
            }

            hint?.let { m ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width / 8f
                    val ch = size.height / 8f
                    val start = Offset((m.from.col + 0.5f) * cw, (m.from.row + 0.5f) * ch)
                    val end = Offset((m.to.col + 0.5f) * cw, (m.to.row + 0.5f) * ch)
                    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                    val head = size.minDimension * 0.07f

                    drawLine(
                        color = Color(0xCC00E676),
                        start = start,
                        end = end,
                        strokeWidth = size.minDimension * 0.03f,
                        cap = StrokeCap.Round
                    )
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

        Spacer(Modifier.height(14.dp))
        Button(onClick = {
            board = START_BOARD.map { it.toMutableList() }
            whiteToMove = true
            selected = null
        }) {
            Text("Tahtayı Sıfırla")
        }
    }
}
