package com.azeolxc.zwrap.engine

object SevenZip {

    private val loadFailure: String? by lazy {
        val error = runCatching {
            System.loadLibrary("zwrap_engine")
        }.exceptionOrNull()
        error?.let { it.message ?: it.javaClass.simpleName }
    }

    @Synchronized
    fun compressZstd(
        input: java.io.File,
        output: java.io.File,
        level: Int
    ): Result {
        loadFailure?.let { return Result(exitCode = -1, output = it) }
        val error = runCatching {
            nativeCompressZstd(
                input.absolutePath,
                output.absolutePath,
                level.coerceIn(1, 19)
            )
        }.getOrElse {
            return Result(
                exitCode = -1,
                output = it.message ?: "Native engine failed"
            )
        }
        return if (error.isEmpty()) {
            Result(exitCode = 0, output = "")
        } else {
            Result(exitCode = 1, output = error)
        }
    }

    data class Result(
        val exitCode: Int,
        val output: String
    ) {
        val isSuccess: Boolean get() = exitCode == 0
    }

    @Synchronized
    fun run(arguments: List<String>): Result {
        loadFailure?.let { return Result(exitCode = -1, output = it) }
        val raw = runCatching {
            nativeRun(arguments.toTypedArray())
        }.getOrElse {
            return Result(
                exitCode = -1,
                output = it.message ?: "Native engine failed"
            )
        }
        return Result(
            exitCode = raw.getOrNull(0)?.toIntOrNull() ?: -1,
            output = raw.getOrNull(1).orEmpty()
        )
    }

    private external fun nativeRun(arguments: Array<String>): Array<String>

    private external fun nativeCompressZstd(
        inputPath: String,
        outputPath: String,
        level: Int
    ): String
}
