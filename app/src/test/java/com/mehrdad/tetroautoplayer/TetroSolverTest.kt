package com.mehrdad.tetroautoplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TetroSolverTest {
    private val emptyBoard = List(9) { "........." }

    @Test
    fun placesThreeDifferentArbitraryShapesOnEmptyBoard() {
        val pieces = listOf(
            listOf("XX", "X."),
            listOf("XXX"),
            listOf(".X", "XX")
        )

        val result = TetroSolver.solve(emptyBoard, pieces)

        assertNotNull(result)
        assertEquals(3, result!!.moves.size)
        assertEquals(setOf(0, 1, 2), result.moves.map { it.pieceIndex }.toSet())
        result.moves.forEach {
            assertTrue(it.row in 0..8)
            assertTrue(it.col in 0..8)
        }
    }

    @Test
    fun findsPlacementThatCompletesAndClearsNearlyFullRow() {
        val board = List(8) { "#########" } + "########."
        val pieces = listOf(listOf("X"), listOf("X"), listOf("X"))

        val result = TetroSolver.solve(board, pieces)

        assertNotNull(result)
        assertTrue("Expected at least one completed line", result!!.linesCleared >= 1)
    }

    @Test
    fun rejectsBoardWithWrongDimensions() {
        val result = TetroSolver.solve(List(8) { "........." },
            listOf(listOf("X"), listOf("X"), listOf("X")))
        assertNull(result)
    }

    @Test
    fun rejectsMissingPiece() {
        val result = TetroSolver.solve(emptyBoard, listOf(listOf("X"), listOf("XX")))
        assertNull(result)
    }
}
