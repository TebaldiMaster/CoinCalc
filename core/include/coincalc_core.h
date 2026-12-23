#ifndef COINCALC_CORE_H
#define COINCALC_CORE_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/* The high 16 bits are the ABI major version and the low 16 bits the minor. */
uint32_t cc_abi_version(void);

enum cc_v1_operation {
    CC_V1_CONVERT = 1,
    CC_V1_PAYMENT = 2,
    CC_V1_WISE_QUOTE = 3,
    CC_V1_CROSS_RATE = 4,
    CC_V1_ROUND = 5,
    CC_V1_QUOTE_SOURCES = 6,
    CC_V1_HISTORY_ATTEMPTS = 7,
    CC_V1_UPDATE_AVAILABLE = 8,
    CC_V1_EXPRESSION = 9,
    CC_V1_HISTORY_CHANGE = 10,
    CC_V1_SCALED_CONVERSION = 11,
    CC_V1_CARD_PURCHASE = 12,
    CC_V1_CATALOG_MANIFEST = 13,
    CC_V1_CATALOG_FILE = 14,
    CC_V1_CARD_RECORDS = 15,
    CC_V1_FORMULA = 16
};

enum cc_v1_error {
    CC_V1_INVALID = -1,
    CC_V1_RANGE = -2,
    CC_V1_BUFFER = -3,
    CC_V1_INTERNAL = -4
};

/* Input is 1–1024 UTF-8 bytes with LF-delimited fields. No final NUL is read.
   CARD_PURCHASE accepts 16 KiB and the CATALOG and CARD_RECORDS operations 4 MiB.
   On success the return value is the number of output bytes, excluding the NUL.
   Call with output=NULL and capacity=0 to query the size, then provide len+1 bytes.
   On error (negative return value) the output buffer is unchanged.
   The caller owns both buffers, which may overlap, and must keep them valid for
   the specified lengths throughout each call. See core/README.md for fields. */
int32_t cc_v1_run(uint32_t operation, const uint8_t *input, size_t input_len,
                  uint8_t *output, size_t output_capacity);

#ifdef __cplusplus
}
#endif
#endif
