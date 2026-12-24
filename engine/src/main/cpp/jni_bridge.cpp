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
    const int devNull = open("/dev/null", O_RDONLY);
    if (devNull >= 0) {
        dup2(devNull, STDIN_FILENO);
        close(devNull);
    }
    const int savedStdout = dup(STDOUT_FILENO);
    const int savedStderr = dup(STDERR_FILENO);
    dup2(pipeFds[1], STDOUT_FILENO);
    dup2(pipeFds[1], STDERR_FILENO);
    close(pipeFds[1]);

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
