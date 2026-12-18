"""Exercise the compiled C ABI using an independent decimal implementation."""
import ctypes
from decimal import Decimal, localcontext
from random import Random
import sys

core = ctypes.CDLL(sys.argv[1])
run = core.cc_v1_run
run.argtypes = ctypes.c_uint32, ctypes.c_char_p, ctypes.c_size_t, ctypes.c_void_p, ctypes.c_size_t
run.restype = ctypes.c_int32


def evaluate(op, *fields):
    data = "\n".join(map(str, fields)).encode("ascii")
    length = run(op, data, len(data), None, 0)
    assert length >= 0, (op, fields, length)
    output = ctypes.create_string_buffer(length + 1)
    assert run(op, data, len(data), output, len(output)) == length
    return output.value.decode("ascii").split("\n")


random = Random(20261218)
with localcontext() as context:
    context.prec = 60
    sqrt = Decimal(evaluate(9, "2 ** 0.5")[0])
    assert abs(sqrt - Decimal(2).sqrt()) < Decimal("0.000000001")
    for _ in range(1000):
        amount = Decimal(random.randrange(100000000)).scaleb(-4)
        rate = Decimal(random.randrange(1, 100000000)).scaleb(-6)
        markup, tax = (Decimal(random.randrange(10000)).scaleb(-2) for _ in range(2))
        principal = amount * rate
        markup_amount = principal * markup / 100
        tax_amount = (principal + markup_amount) * tax / 100
        assert Decimal(evaluate(1, amount, rate)[0]) == principal
        total = principal + markup_amount + tax_amount
        assert tuple(map(Decimal, evaluate(2, amount, rate, markup, tax))) == (
            total, principal, markup_amount, tax_amount, 0
        )
print("1000 conversions and 1000 payment estimates matched Python Decimal exactly")
