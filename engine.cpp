#include <jni.h>
#include <string>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_chessgemini_engine_EngineBridge_nativeBestMove(
        JNIEnv* env,
        jobject /* thiz */,
        jstring fen_,
        jint depth) {
    (void)depth;
    const char* raw = env->GetStringUTFChars(fen_, nullptr);
    std::string fen(raw ? raw : "");
    if (raw) env->ReleaseStringUTFChars(fen_, raw);

    // Başlangıç pozisyonu için basit açılış yanıtı
    std::string move = "e2e4";
    if (fen.find(" b ") != std::string::npos &&
        fen.find("4P3") != std::string::npos) {
        move = "e7e5";
    }
    return env->NewStringUTF(move.c_str());
}
