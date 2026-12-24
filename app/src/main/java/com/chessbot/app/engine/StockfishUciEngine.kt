package com.chessbot.app.engine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
/** UCI bridge. Install a GPL-compliant Android Stockfish executable at filesDir/engine/stockfish. */
class StockfishUciEngine(private val engineFile:File){
 suspend fun bestMove(fen:String,depth:Int=12):Result<String> = withContext(Dispatchers.IO){
  runCatching{
   require(engineFile.exists()&&engineFile.canExecute()){ "Stockfish binary is missing. Install an Android Stockfish executable first." }
   require(depth in 1..30){"Depth must be between 1 and 30."}
   val process=ProcessBuilder(engineFile.absolutePath).redirectErrorStream(true).start()
   try{
    val writer=process.outputStream.bufferedWriter();val reader=process.inputStream.bufferedReader()
    fun send(s:String){writer.write(s);writer.newLine();writer.flush()}
    fun readUntil(marker:String):String{val out=StringBuilder();while(true){val line=reader.readLine()?:error("Stockfish closed output.");out.append(line).append('\n');if(line.startsWith(marker))return out.toString()}}
    send("uci");readUntil("uciok");send("isready");readUntil("readyok")
    send("position fen $fen");send("go depth $depth")
    val best=readUntil("bestmove ").substringAfter("bestmove ").substringBefore(' ').trim()
    require(best.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?"))){"Stockfish returned an invalid move."};best
   }finally{runCatching{process.outputStream.bufferedWriter().apply{write("quit\n");flush()}};process.waitFor(2,TimeUnit.SECONDS);if(process.isAlive)process.destroyForcibly()}
  }
 }
}
