#include "coincalc_core.h"

#include <assert.h>
#include <stdlib.h>
#include <string.h>

static void expect(uint32_t op, const char *input, const char *expected) {
    const uint8_t *bytes = (const uint8_t *)input;
    size_t input_len = strlen(input);
    int32_t length = cc_v1_run(op, bytes, input_len, NULL, 0);
    assert(length >= 0 && (size_t)length == strlen(expected));
    uint8_t *output = malloc((size_t)length + 1);
    assert(output);
    memset(output, 42, (size_t)length + 1);
    assert(cc_v1_run(op, bytes, input_len, output, (size_t)length) == CC_V1_BUFFER);
    assert(output[0] == 42);
    assert(cc_v1_run(op, bytes, input_len, output, (size_t)length + 1) == length);
    assert(strcmp((const char *)output, expected) == 0);
    free(output);
}

int main(void) {
    assert(cc_abi_version() == 0x00010002);
    expect(CC_V1_CONVERT, "0.1\n0.2", "0.02");
    expect(CC_V1_CONVERT, "1000000000000\n0.00000001", "10000");
    expect(CC_V1_PAYMENT, "20\n5\n4\n3.5", "107.64\n100\n4\n3.64\n0");
    expect(CC_V1_PAYMENT, "20\n5\n\n3.5", "103.5\n100\n0\n3.5\n1");
    expect(CC_V1_PAYMENT, "20\n5\n0\n0", "100\n100\n0\n0\n0");
    expect(CC_V1_WISE_QUOTE, "200\n100\n5\n2\n", "980\n4\n4.9");
    expect(CC_V1_WISE_QUOTE, "100\n100\n5\n2\n489.99", "489.99\n2\n4.8999");
    expect(CC_V1_WISE_QUOTE, "100\n100\n5\n2\n0", "0\n2\n0");
    expect(CC_V1_CROSS_RATE, "25000\n0.2", "125000");
    expect(CC_V1_ROUND, "2.345\n2", "2.34");
    expect(CC_V1_ROUND, "2.355\n2", "2.36");
    expect(CC_V1_ROUND, "-2.355\n2", "-2.36");
    expect(CC_V1_QUOTE_SOURCES, "wise\n0\n1", "wise\nerapi\nyahoo\nfrankfurter");
    expect(CC_V1_QUOTE_SOURCES, "wise\n0\n0", "wise");
    expect(CC_V1_UPDATE_AVAILABLE, "ios\n0.6.0\nios-v0.6.0-r2\n1\n1\n0", "1");
    expect(CC_V1_UPDATE_AVAILABLE, "linux\nv0.6.0\nwindows-v0.7.0-r1\n1\n0\n0", "0");
    expect(CC_V1_UPDATE_AVAILABLE, "android\n0.6.0\nandroid-v0.6.1-r1\n0\n1\n0", "0");
    expect(CC_V1_UPDATE_AVAILABLE, "android\n0.6.0\nandroid-v0.6.1-r1\n1\n1\n1", "0");
    expect(CC_V1_UPDATE_AVAILABLE, "linux\n0.4.4\nlinux-v0.4.4.1\n0\n0\n0", "1");
    expect(CC_V1_EXPRESSION, "1.234,56 + 0,01", "1234.57");
    expect(CC_V1_EXPRESSION, "0.1 + 0.2", "0.3");
    expect(CC_V1_EXPRESSION, "200 + 10%", "200.1");
    expect(CC_V1_EXPRESSION, "2 ** 3 ** 2", "512");
    expect(CC_V1_EXPRESSION, "-2 ** 2", "-4");
    expect(CC_V1_EXPRESSION, "2 ** -2", "0.25");
    expect(CC_V1_EXPRESSION, "-5 % 2", "1");
    expect(CC_V1_EXPRESSION, "1e-8 + 2e-8", "0.00000003");
    expect(CC_V1_HISTORY_CHANGE, "5\n4.75", "-5");
    expect(CC_V1_FORMULA, "10+5\nterms\nUSD\n2", "10 USD + 5 USD = 15 USD");

    expect(CC_V1_SCALED_CONVERSION, "0.1 + 0.2\n1.5\n1\n1\n2", "0.45");
    expect(CC_V1_SCALED_CONVERSION, "-2,5\n3e-3\n1000\n1\n2", "-7.50");
    expect(CC_V1_SCALED_CONVERSION, "100\n0\n1\n1\n3", "0.000");
    /* The spread added to the reference rate and the rate that already includes it cost the same. */
#define USD_BRL "20\n1\t1\t2\tUSD\tBRL\n"
#define IOF "\ntax\tiof\t3.5\tconverted_plus_markup\tdecree\t2025-05-23"
    expect(CC_V1_CARD_PURCHASE,
           USD_BRL "rate\treference\terapi\tUSD\tBRL\t5\t2026-12-22\nmarkup\tadded\t4\tissuer\t2026-12-18" IOF,
           "status\ttotal\ndisplay\t107.64\ntotal\t107.64\tBRL\npurchase\t20.00\tUSD\n"
           "rate\treference\terapi\tUSD\tBRL\t5\t2026-12-22\nconverted\t100.00\n"
           "markup\tadded\t4\t4.00\tissuer\t2026-12-18\n"
           "tax\tiof\t3.5\tconverted_plus_markup\t3.64\tdecree\t2025-05-23\t104.00");
    expect(CC_V1_CARD_PURCHASE,
           USD_BRL "rate\tissuer\tbank\tUSD\tBRL\t5.2\t\nmarkup\tembedded\t\tissuer\t" IOF,
           "status\ttotal\ndisplay\t107.64\ntotal\t107.64\tBRL\npurchase\t20.00\tUSD\n"
           "rate\tissuer\tbank\tUSD\tBRL\t5.2\t\nconverted\t104.00\nmarkup\tembedded\t\t\tissuer\t\n"
           "tax\tiof\t3.5\tconverted_plus_markup\t3.64\tdecree\t2025-05-23\t104.00");
    uint8_t in_place[] = "0.1\n0.2";
    assert(cc_v1_run(CC_V1_CONVERT, in_place, 7, in_place, sizeof in_place) == 4);
    assert(strcmp((char *)in_place, "0.02") == 0);
    assert(cc_v1_run(999, (const uint8_t *)"1", 1, NULL, 0) == CC_V1_INVALID);
    assert(cc_v1_run(CC_V1_CONVERT, NULL, 1, NULL, 0) == CC_V1_INVALID);
    assert(cc_v1_run(CC_V1_EXPRESSION, (const uint8_t *)"1/0", 3, NULL, 0) == CC_V1_INVALID);
    assert(cc_v1_run(CC_V1_CONVERT, (const uint8_t *)"1\n0", 3, NULL, 0) == CC_V1_INVALID);
    const uint8_t bad_utf8[] = {255};
    assert(cc_v1_run(CC_V1_EXPRESSION, bad_utf8, 1, NULL, 0) == CC_V1_INVALID);
    const char *overflow = "79228162514264337593543950335\n2";
    assert(cc_v1_run(CC_V1_CONVERT, (const uint8_t *)overflow, strlen(overflow), NULL, 0) == CC_V1_RANGE);
}
