
#include <windows.h>
#include <jni.h>
#include <jvmti.h>
#include <atomic>
#include <cstring>
#include <cstdio>

namespace {
    std::atomic<bool> g_attached{ false };

    void Log(const char* message) {
        char path[MAX_PATH]{};
        char line[1024]{};

        DWORD length = GetTempPathA(MAX_PATH, path);
        if (length == 0 || length >= MAX_PATH) return;

        strcat_s(path, MAX_PATH, "Airthz.log");

        HANDLE file = CreateFileA(
            path,
            FILE_APPEND_DATA,
            FILE_SHARE_READ | FILE_SHARE_WRITE,
            nullptr,
            OPEN_ALWAYS,
            FILE_ATTRIBUTE_NORMAL,
            nullptr
        );

        if (file == INVALID_HANDLE_VALUE) return;

        sprintf_s(line, "%s\r\n", message);

        DWORD written = 0;
        WriteFile(
            file, line,
            static_cast<DWORD>(strlen(line)),
            &written, nullptr
        );

        CloseHandle(file);
    }

    bool IsMinecraftClass(const char* name) {
        return name &&
            (strstr(name, "net/minecraft/client/Minecraft") ||
                strstr(name, "net/minecraft/class_310") ||
                strstr(name, "net/minecraft/client/main/Main"));
    }

    void LogClass(jvmtiEnv* jvmti, jclass klass) {
        char* signature = nullptr;

        if (jvmti->GetClassSignature(
            klass, &signature, nullptr
        ) != JVMTI_ERROR_NONE || !signature) {
            return;
        }

        if (IsMinecraftClass(signature)) {
            char message[512]{};

            sprintf_s(
                message,
                "[Airthz] Minecraft class detected: %s",
                signature
            );

            Log(message);
        }

        jvmti->Deallocate(
            reinterpret_cast<unsigned char*>(signature)
        );
    }

    void JNICALL OnClassPrepare(
        jvmtiEnv* jvmti,
        JNIEnv*,
        jthread,
        jclass klass
    ) {
        LogClass(jvmti, klass);
    }

    jint InitializeAgent(JavaVM* vm, bool scanExisting) {
        if (!vm) return JNI_ERR;

        jvmtiEnv* jvmti = nullptr;

        if (vm->GetEnv(
            reinterpret_cast<void**>(&jvmti),
            JVMTI_VERSION_1_2
        ) != JNI_OK || !jvmti) {
            return JNI_ERR;
        }

        JNIEnv* jni = nullptr;

        if (vm->GetEnv(
            reinterpret_cast<void**>(&jni),
            JNI_VERSION_1_8
        ) != JNI_OK || !jni) {
            return JNI_ERR;
        }

        jvmtiEventCallbacks callbacks{};
        callbacks.ClassPrepare = &OnClassPrepare;

        if (jvmti->SetEventCallbacks(
            &callbacks, sizeof(callbacks)
        ) != JVMTI_ERROR_NONE) {
            Log("[Airthz] Failed to register callbacks.");
            return JNI_ERR;
        }

        if (jvmti->SetEventNotificationMode(
            JVMTI_ENABLE,
            JVMTI_EVENT_CLASS_PREPARE,
            nullptr
        ) != JVMTI_ERROR_NONE) {
            Log("[Airthz] Failed to enable ClassPrepare.");
            return JNI_ERR;
        }

        g_attached.store(true);
        Log("[Airthz] Agent attached successfully.");

        if (scanExisting) {
            jint count = 0;
            jclass* classes = nullptr;

            if (jvmti->GetLoadedClasses(
                &count, &classes
            ) == JVMTI_ERROR_NONE) {

                for (jint i = 0; i < count; ++i) {
                    LogClass(jvmti, classes[i]);
                    jni->DeleteLocalRef(classes[i]);
                }

                if (classes) {
                    jvmti->Deallocate(
                        reinterpret_cast<unsigned char*>(classes)
                    );
                }

                Log("[Airthz] Existing class scan completed.");
            }
            else {
                Log("[Airthz] Existing class scan failed.");
            }
        }

        return JNI_OK;
    }
}

extern "C" __declspec(dllexport)
jint JNICALL Agent_OnLoad(JavaVM* vm, char*, void*) {
    return InitializeAgent(vm, false);
}

extern "C" __declspec(dllexport)
jint JNICALL Agent_OnAttach(JavaVM* vm, char*, void*) {
    return InitializeAgent(vm, true);
}

extern "C" __declspec(dllexport)
void JNICALL Agent_OnUnload(JavaVM*) {
    g_attached.store(false);
    Log("[Airthz] Agent unloaded.");
}

BOOL WINAPI DllMain(HINSTANCE, DWORD, LPVOID) {
    return TRUE;
}
