package com.mehrdad.tetroautoplayer

/**
 * Exhaustively searches the three available pieces in every order and every
 * legal placement. A completed row or column is cleared after each placement.
 * Coordinates in the result are zero-based board row/column indices.
 */
object TetroSolver {
    data class Cell(val row: Int, val col: Int)
    data class Piece(val cells: List<Cell>)
    data class Move(val pieceIndex: Int, val row: Int, val col: Int)
    data class Result(val moves: List<Move>, val linesCleared: Int, val score: Int)

    private data class SearchResult(
        val moves: List<Move>,
        val cleared: Int,
        val score: Int
    )

    fun solve(boardRows: List<String>, pieceRows: List<List<String>>): Result? {
        if (boardRows.size != 9 || boardRows.any { it.length != 9 }) return null
        val board = Array(9) { r -> BooleanArray(9) { c -> boardRows[r][c] != '.' } }
        val pieces = pieceRows.mapNotNull { rows -> parsePiece(rows) }
        if (pieces.size != 3) return null

        val best = search(board, pieces, 0, emptyList(), 0) ?: return null
        return Result(best.moves, best.cleared, best.score)
    }

    private fun parsePiece(rows: List<String>): Piece? {
        if (rows.isEmpty()) return null
        val cells = mutableListOf<Cell>()
        rows.forEachIndexed { r, line ->
            line.forEachIndexed { c, ch -> if (ch != '.') cells.add(Cell(r, c)) }
        }
        if (cells.isEmpty()) return null
        val minR = cells.minOf { it.row }
        val minC = cells.minOf { it.col }
        return Piece(cells.map { Cell(it.row - minR, it.col - minC) })
    }

    private fun search(
        board: Array<BooleanArray>,
        pieces: List<Piece>,
        usedMask: Int,
        moves: List<Move>,
        clearedSoFar: Int
    ): SearchResult? {
        if (usedMask == 0b111) {
            val quality = boardQuality(board)
            return SearchResult(moves, clearedSoFar, clearedSoFar * 100_000 - quality)
        }

        var best: SearchResult? = null
        for (pieceIndex in pieces.indices) {
            val bit = 1 shl pieceIndex
            if (usedMask and bit != 0) continue
            val piece = pieces[pieceIndex]
            val height = piece.cells.maxOf { it.row } + 1
            val width = piece.cells.maxOf { it.col } + 1

            for (top in 0..(9 - height)) {
                for (left in 0..(9 - width)) {
                    if (!fits(board, piece, top, left)) continue
                    val next = copyBoard(board)
                    piece.cells.forEach { next[top + it.row][left + it.col] = true }
                    val cleared = clearFullLines(next)
                    val candidate = search(
                        next, pieces, usedMask or bit,
                        moves + Move(pieceIndex, top, left),
                        clearedSoFar + cleared
                    ) ?: continue
                    if (best == null || candidate.score > best.score) best = candidate
                }
            }
        }
        return best
    }

    private fun fits(board: Array<BooleanArray>, piece: Piece, top: Int, left: Int): Boolean =
        piece.cells.all { !board[top + it.row][left + it.col] }

    private fun copyBoard(board: Array<BooleanArray>): Array<BooleanArray> =
        Array(9) { r -> board[r].clone() }

    /** Clears all simultaneously completed rows and columns. */
    private fun clearFullLines(board: Array<BooleanArray>): Int {
        val fullRows = (0 until 9).filter { r -> (0 until 9).all { c -> board[r][c] } }
        val fullCols = (0 until 9).filter { c -> (0 until 9).all { r -> board[r][c] } }
        if (fullRows.isEmpty() && fullCols.isEmpty()) return 0
        fullRows.forEach { r -> for (c in 0 until 9) board[r][c] = false }
        fullCols.forEach { c -> for (r in 0 until 9) board[r][c] = false }
        return fullRows.size + fullCols.size
    }

    // Lower values are preferred: fewer occupied cells and fewer nearly-full lines.
    private fun boardQuality(board: Array<BooleanArray>): Int {
        var occupied = 0
        var pressure = 0
        for (r in 0 until 9) {
            var count = 0
            for (c in 0 until 9) if (board[r][c]) { occupied++; count++ }
            if (count >= 7) pressure += (count - 6) * (count - 6) * 3
        }
        for (c in 0 until 9) {
            val count = (0 until 9).count { r -> board[r][c] }
            if (count >= 7) pressure += (count - 6) * (count - 6) * 3
        }
        return occupied + pressure
    }
}
