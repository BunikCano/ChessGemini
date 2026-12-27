package com.chessgemini.model

data class Square(val row: Int, val col: Int)

data class Move(val from: Square, val to: Square) {
    companion object {
        fun fromUci(uci: String): Move? {
            if (uci.length < 4) return null
            val fromCol = uci[0] - 'a'
            val fromRow = 8 - (uci[1] - '1')
            val toCol = uci[2] - 'a'
            val toRow = 8 - (uci[3] - '1')
            if (fromCol !in 0..7 || fromRow !in 0..7 || toCol !in 0..7 || toRow !in 0..7) {
                return null
            }
            return Move(Square(fromRow, fromCol), Square(toRow, toCol))
        }
    }
}
