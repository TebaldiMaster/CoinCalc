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
    if (size <= 0) return NULL;
    uint8_t *input = malloc((size_t)size);
    if (!input) return NULL;
    (*env)->GetByteArrayRegion(env, request, 0, size, (jbyte *)input);

    const int32_t len = cc_v1_run((uint32_t)operation, input, (size_t)size, NULL, 0);
    const size_t capacity = len < 0 ? 0 : (size_t)len + 1;
    uint8_t *output = capacity ? malloc(capacity) : NULL;
    if (!output) {
        free(input);
        return NULL;
    }

    jbyteArray result = NULL;
    if (cc_v1_run((uint32_t)operation, input, (size_t)size, output, capacity) == len) {
        result = (*env)->NewByteArray(env, len);
        if (result) (*env)->SetByteArrayRegion(env, result, 0, len, (const jbyte *)output);
    }
    free(output);
    free(input);
    return result;
}
