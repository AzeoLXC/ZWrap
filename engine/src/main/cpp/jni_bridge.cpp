// JNI bridge to the 7-Zip console engine (the Alone2/7zz bundle).
//
// The engine entry point Main2() parses the same command line as the
// 7zz program and writes its report to stdout/stderr. This bridge
// captures both streams through a pipe so callers get the full report
// and the exit code back, instead of losing it to logcat.

#include <jni.h>

#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <thread>
#include <vector>

#include <fcntl.h>
#include <unistd.h>

extern int Main2(int numArgs, char *args[]);

namespace {

struct CapturedRun {
    int exitCode;
    std::string output;
};

CapturedRun RunEngine(const std::vector<std::string> &arguments) {
    int pipeFds[2];
    if (pipe(pipeFds) != 0) {
        return {-1, "failed to create capture pipe"};
    }

    fflush(stdout);
    fflush(stderr);
    // The console engine prompts on stdin for missing passwords and
    // overwrite answers. Point stdin at /dev/null so a missing answer
    // fails fast instead of hanging the calling thread forever.
    const int savedStdin = dup(STDIN_FILENO);
    const int savedStdout = dup(STDOUT_FILENO);
    const int savedStderr = dup(STDERR_FILENO);
    const int devNull = open("/dev/null", O_RDONLY);
    if (savedStdin < 0 || savedStdout < 0 || savedStderr < 0 ||
        devNull < 0) {
        if (savedStdin >= 0) close(savedStdin);
        if (savedStdout >= 0) close(savedStdout);
        if (savedStderr >= 0) close(savedStderr);
        if (devNull >= 0) close(devNull);
        close(pipeFds[0]);
        close(pipeFds[1]);
        return {-1, "failed to redirect engine streams"};
    }
    bool redirected = dup2(devNull, STDIN_FILENO) >= 0;
    close(devNull);
    redirected = dup2(pipeFds[1], STDOUT_FILENO) >= 0 && redirected;
    redirected = dup2(pipeFds[1], STDERR_FILENO) >= 0 && redirected;
    close(pipeFds[1]);
    if (!redirected) {
        dup2(savedStdin, STDIN_FILENO);
        dup2(savedStdout, STDOUT_FILENO);
        dup2(savedStderr, STDERR_FILENO);
        close(savedStdin);
        close(savedStdout);
        close(savedStderr);
        close(pipeFds[0]);
        return {-1, "failed to redirect engine streams"};
    }

    std::string output;
    std::thread reader([&output, readFd = pipeFds[0]] {
        char buffer[8192];
        ssize_t count;
        while ((count = read(readFd, buffer, sizeof(buffer))) > 0) {
            output.append(buffer, static_cast<size_t>(count));
        }
        close(readFd);
    });

    std::vector<char *> argv;
    argv.reserve(arguments.size() + 1);
    argv.push_back(const_cast<char *>("7zz"));
    for (const auto &argument : arguments) {
        argv.push_back(const_cast<char *>(argument.c_str()));
    }

    const int exitCode = Main2(static_cast<int>(argv.size()), argv.data());

    fflush(stdout);
    fflush(stderr);
    dup2(savedStdin, STDIN_FILENO);
    dup2(savedStdout, STDOUT_FILENO);
    dup2(savedStderr, STDERR_FILENO);
    close(savedStdin);
    close(savedStdout);
    close(savedStderr);

    reader.join();
    return {exitCode, output};
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_com_azeolxc_zwrap_engine_SevenZip_nativeRun(
    JNIEnv *env, jobject /*thiz*/, jobjectArray args) {
    const jsize count = env->GetArrayLength(args);
    std::vector<std::string> arguments;
    arguments.reserve(static_cast<size_t>(count));
    for (jsize i = 0; i < count; ++i) {
        auto element = static_cast<jstring>(env->GetObjectArrayElement(args, i));
        const char *utf = env->GetStringUTFChars(element, nullptr);
        arguments.emplace_back(utf != nullptr ? utf : "");
        if (utf != nullptr) {
            env->ReleaseStringUTFChars(element, utf);
        }
        env->DeleteLocalRef(element);
    }

    const CapturedRun run = RunEngine(arguments);

    jclass stringClass = env->FindClass("java/lang/String");
    jobjectArray result = env->NewObjectArray(2, stringClass, nullptr);
    env->SetObjectArrayElement(
        result, 0, env->NewStringUTF(std::to_string(run.exitCode).c_str()));
    env->SetObjectArrayElement(
        result, 1, env->NewStringUTF(run.output.c_str()));
    return result;
}

// zstd compression: upstream 7-Zip bundles only the decoder, so this
// streams one file through the official zstd library instead.
#include <zstd.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_azeolxc_zwrap_engine_SevenZip_nativeCompressZstd(
    JNIEnv *env, jobject /*thiz*/, jstring inputPath, jstring outputPath,
    jint level) {
    const char *inputUtf = env->GetStringUTFChars(inputPath, nullptr);
    const char *outputUtf = env->GetStringUTFChars(outputPath, nullptr);
    std::string input = inputUtf != nullptr ? inputUtf : "";
    std::string output = outputUtf != nullptr ? outputUtf : "";
    if (inputUtf != nullptr) env->ReleaseStringUTFChars(inputPath, inputUtf);
    if (outputUtf != nullptr) env->ReleaseStringUTFChars(outputPath, outputUtf);

    auto fail = [env](const std::string &message) {
        return env->NewStringUTF(message.c_str());
    };

    FILE *in = fopen(input.c_str(), "rb");
    if (in == nullptr) return fail("Could not open input file");
    FILE *out = fopen(output.c_str(), "wb");
    if (out == nullptr) {
        fclose(in);
        return fail("Could not create output file");
    }
    ZSTD_CCtx *ctx = ZSTD_createCCtx();
    if (ctx == nullptr) {
        fclose(in);
        fclose(out);
        return fail("Could not create zstd compressor");
    }
    fseeko(in, 0, SEEK_END);
    const off_t inputSize = ftello(in);
    fseeko(in, 0, SEEK_SET);
    ZSTD_CCtx_setParameter(ctx, ZSTD_c_compressionLevel, level);
    ZSTD_CCtx_setParameter(ctx, ZSTD_c_checksumFlag, 1);
    if (inputSize >= 0) {
        ZSTD_CCtx_setPledgedSrcSize(
            ctx, static_cast<unsigned long long>(inputSize));
    }

    std::vector<char> inBuffer(ZSTD_CStreamInSize());
    std::vector<char> outBuffer(ZSTD_CStreamOutSize());
    std::string error;
    bool done = false;
    while (!done && error.empty()) {
        const size_t read = fread(inBuffer.data(), 1, inBuffer.size(), in);
        const bool last = read < inBuffer.size();
        if (last && ferror(in)) {
            error = "Could not read input file";
            break;
        }
        ZSTD_inBuffer inBuf{inBuffer.data(), read, 0};
        const ZSTD_EndDirective mode = last ? ZSTD_e_end : ZSTD_e_continue;
        do {
            ZSTD_outBuffer outBuf{outBuffer.data(), outBuffer.size(), 0};
            const size_t ret = ZSTD_compressStream2(ctx, &outBuf, &inBuf, mode);
            if (ZSTD_isError(ret)) {
                error = ZSTD_getErrorName(ret);
                break;
            }
            if (outBuf.pos > 0 &&
                fwrite(outBuffer.data(), 1, outBuf.pos, out) != outBuf.pos) {
                error = "Could not write output file";
                break;
            }
            done = last && ret == 0;
        } while (inBuf.pos < inBuf.size || (last && !done));
    }
    ZSTD_freeCCtx(ctx);
    fclose(in);
    if (fclose(out) != 0 && error.empty()) {
        error = "Could not write output file";
    }
    if (!error.empty()) {
        remove(output.c_str());
    }
    return fail(error);
}
