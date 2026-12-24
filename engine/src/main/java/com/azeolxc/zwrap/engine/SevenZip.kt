package com.azeolxc.zwrap.engine

/**
 * Entry point to the native 7-Zip engine.
 *
 * Arguments follow the 7zz command line, for example
 * `listOf("a", "-t7z", "-psecret", "-mhe=on", archive, file)` to create
 * a password-protected 7z archive with encrypted headers, or
 * `listOf("x", "-psecret", "-o/out", archive)` to extract one.
 *
 * The engine keeps process-wide state, so calls are serialized here.
 * Callers that need progress or cancellation get a richer API in a
 * later phase; this surface proves the engine itself.
 */
object SevenZip {

    /**
     * Compresses one file to zstd. Upstream 7-Zip bundles only the
     * decoder, so creation goes through the zstd library directly.
     */
    @Synchronized
    fun compressZstd(
        input: java.io.File,
        output: java.io.File,
        level: Int
    ): Result {
        val error = nativeCompressZstd(
            input.absolutePath,
            output.absolutePath,
            level.coerceIn(1, 19)
        )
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

    init {
        System.loadLibrary("zwrap_engine")
    }

    @Synchronized
    fun run(arguments: List<String>): Result {
        val raw = nativeRun(arguments.toTypedArray())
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
