#include <jni.h>
#include <chrono>
#include <string>
#include <algorithm>
#include <cstdlib>

#include "lua.h"
#include "lualib.h"
#include "luacode.h"

namespace {
struct RuntimeContext {
    std::string output;
    std::chrono::steady_clock::time_point deadline;
};

void appendLimited(RuntimeContext* context, const std::string& value) {
    if (context == nullptr || context->output.size() >= 16000) return;
    const size_t remaining = 16000 - context->output.size();
    context->output.append(value, 0, std::min(remaining, value.size()));
}

int nativePrint(lua_State* state) {
    auto* context = static_cast<RuntimeContext*>(lua_callbacks(state)->userdata);
    const int count = lua_gettop(state);
    std::string line;

    for (int i = 1; i <= count; ++i) {
        size_t length = 0;
        const char* value = luaL_tolstring(state, i, &length);
        if (i > 1) line += "\t";
        if (value != nullptr) line.append(value, length);
        lua_pop(state, 1);
    }

    line += "\n";
    appendLimited(context, line);
    return 0;
}

void executionInterrupt(lua_State* state, int gc) {
    if (gc == -1) return;
    auto* context = static_cast<RuntimeContext*>(lua_callbacks(state)->userdata);
    if (context != nullptr &&
        std::chrono::steady_clock::now() > context->deadline) {
        luaL_error(state, "Execution stopped: time limit is 3 seconds.");
    }
}
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_bsblox_MainActivity_nativeExecute(JNIEnv* env, jobject, jstring source) {
    if (source == nullptr) {
        return env->NewStringUTF("Error: empty source.");
    }

    const char* sourceChars = env->GetStringUTFChars(source, nullptr);
    if (sourceChars == nullptr) {
        return env->NewStringUTF("Error: could not read source text.");
    }

    const std::string sourceText(sourceChars);
    env->ReleaseStringUTFChars(source, sourceChars);

    RuntimeContext context;
    context.deadline = std::chrono::steady_clock::now() + std::chrono::seconds(3);
    context.output = "[bsblox] Luau standalone runtime\n";

    lua_State* state = luaL_newstate();
    if (state == nullptr) {
        appendLimited(&context, "Error: could not create Luau VM.\n");
        return env->NewStringUTF(context.output.c_str());
    }

    luaL_openlibs(state);

    lua_pushcfunction(state, nativePrint, "print");
    lua_setglobal(state, "print");

    lua_callbacks(state)->userdata = &context;
    lua_callbacks(state)->interrupt = executionInterrupt;

    // The VM has no Roblox globals, executor APIs, filesystem, or network bridge.
    luaL_sandbox(state);

    size_t bytecodeSize = 0;
    char* bytecode = luau_compile(sourceText.data(), sourceText.size(), nullptr, &bytecodeSize);

    if (bytecode == nullptr) {
        appendLimited(&context, "Compile error: Luau compiler returned no bytecode.\n");
    } else {
        const int loadStatus = luau_load(state, "bsblox-editor", bytecode, bytecodeSize, 0);
        free(bytecode);

        if (loadStatus != 0) {
            const char* error = lua_tostring(state, -1);
            appendLimited(&context, "Load error: ");
            appendLimited(&context, error ? error : "unknown error");
            appendLimited(&context, "\n");
        } else {
            const int runStatus = lua_pcall(state, 0, 0, 0);
            if (runStatus != 0) {
                const char* error = lua_tostring(state, -1);
                appendLimited(&context, "Runtime error: ");
                appendLimited(&context, error ? error : "unknown error");
                appendLimited(&context, "\n");
            } else {
                appendLimited(&context, "[bsblox] Finished successfully.\n");
            }
        }
    }

    lua_close(state);
    return env->NewStringUTF(context.output.c_str());
}
