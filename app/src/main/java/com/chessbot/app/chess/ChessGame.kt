package com.chessbot.app.chess
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.Move
/** Legal chess state backed by chesslib. */
class ChessGame(initialFen:String?=null){
 private val board=Board().apply{setEnableEvents(false);if(initialFen!=null)loadFromFen(initialFen)}
 fun fen():String=board.fen
 fun legalMovesUci():List<String> = board.legalMoves().map(Move::toString)
 fun playUci(uci:String):String{
  val move=uci.trim().lowercase()
  require(move.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?"))){"Invalid UCI move format."}
  val legal=board.legalMoves().firstOrNull{it.toString().equals(move,true)}?:throw IllegalArgumentException("Illegal move: $move")
  board.doMove(legal);return fen()
 }
 fun undo():String{board.undoMove();return fen()}
 fun isCheckmate()=board.isMated
 fun isStalemate()=board.isStaleMate
 fun isDraw()=board.isDraw
 fun reset(){board.loadFromFen(Board().fen)}
}
