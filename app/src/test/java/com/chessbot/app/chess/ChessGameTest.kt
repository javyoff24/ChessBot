package com.chessbot.app.chess
import org.junit.Assert.*
import org.junit.Test
class ChessGameTest{
 @Test fun initialPositionHasTwentyLegalMoves(){assertEquals(20,ChessGame().legalMovesUci().size)}
 @Test fun legalMoveUpdatesFen(){assertTrue(ChessGame().playUci("e2e4").startsWith("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b"))}
 @Test(expected=IllegalArgumentException::class) fun illegalMoveIsRejected(){ChessGame().playUci("e2e5")}
 @Test fun undoRestoresInitialPosition(){val game=ChessGame();val initial=game.fen();game.playUci("e2e4");assertEquals(initial,game.undo())}
}
