package com.chessbot.app.engine
import android.content.Context
import java.io.File
import java.io.InputStream
/** Copies a legally obtained Android Stockfish executable into app-private storage. */
object StockfishInstaller {
 fun install(context:Context,source:InputStream):File {
  val dir=File(context.filesDir,"engine").apply{mkdirs()}
  val target=File(dir,"stockfish")
  source.use{input->target.outputStream().use{output->input.copyTo(output)}}
  check(target.setExecutable(true,true)||target.canExecute()){"Could not mark Stockfish executable."}
  return target
 }
 fun engineFile(context:Context)=File(context.filesDir,"engine/stockfish")
}
