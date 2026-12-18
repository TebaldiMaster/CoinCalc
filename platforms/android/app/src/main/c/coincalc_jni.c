#include <jni.h>
#include <stdlib.h>

#include "coincalc_core.h"

JNIEXPORT jint JNICALL Java_com_tebaldi_coincalc_service_NativeCore_abiVersion(
        JNIEnv *env, jobject self) {
    (void)env;
    (void)self;
    return (jint)cc_abi_version();
}

JNIEXPORT jbyteArray JNICALL Java_com_tebaldi_coincalc_service_NativeCore_invoke(
        JNIEnv *env, jobject self, jint operation, jbyteArray request) {
    (void)self;
    if (!request) return NULL;
    const jsize size = (*env)->GetArrayLength(env, request);
    uint8_t input[1024];
    if (size <= 0 || (size_t)size > sizeof input) return NULL;
    (*env)->GetByteArrayRegion(env, request, 0, size, (jbyte *)input);
    if ((*env)->ExceptionCheck(env)) return NULL;

    const int32_t len = cc_v1_run((uint32_t)operation, input, (size_t)size, NULL, 0);
    if (len < 0) return NULL;
    const size_t capacity = (size_t)len + 1;
    uint8_t *output = malloc(capacity);
    if (!output) return NULL;

    jbyteArray result = NULL;
    if (cc_v1_run((uint32_t)operation, input, (size_t)size, output, capacity) == len) {
        result = (*env)->NewByteArray(env, len);
        if (result) (*env)->SetByteArrayRegion(env, result, 0, len, (const jbyte *)output);
    }
    free(output);
    return result;
}
