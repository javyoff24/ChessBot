package com.chessbot.app.training
import com.chessbot.app.chess.ChessGame
import com.chessbot.app.engine.StockfishUciEngine
/** Applies engine moves only to ChessBot's local training board. */
class TrainingMoveRunner(private val engine:StockfishUciEngine){
 suspend fun playEngineMove(game:ChessGame,depth:Int=12):Result<String>{
  val fen=game.fen()
  return engine.bestMove(fen,depth).mapCatching{uci->require(uci in game.legalMovesUci()){"Engine move failed legal validation."};game.playUci(uci)}
 }
}
