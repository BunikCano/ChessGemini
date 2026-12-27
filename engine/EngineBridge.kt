package com.chessgemini.engine

import com.chessgemini.model.Move

object EngineBridge {
    init {
        System.loadLibrary("chessgemini")
    }

    private external fun nativeBestMove(fen: String, depth: Int): String

    fun bestMove(board: List<List<Char>>, whiteToMove: Boolean, depth: Int = 4): Move? {
        val fen = toFen(board, whiteToMove)
        return Move.fromUci(nativeBestMove(fen, depth))
    }

    private fun toFen(board: List<List<Char>>, whiteToMove: Boolean): String {
        val rows = board.joinToString("/") { row ->
            val sb = StringBuilder()
            var empty = 0
            for (c in row) {
                if (c == '.') {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(c)
                }
            }
            if (empty > 0) sb.append(empty)
            sb.toString()
        }
        val turn = if (whiteToMove) "w" else "b"
        return "$rows $turn - - 0 1"
    }
}
