"""Version 2-L byte symbols for the eggs and an independent, strict reader."""
from itertools import groupby
import unittest


# Powers of 2 and their inverses in GF(256). Only these tables are shared.
EXP = [1]
for _ in range(254):
    value = EXP[-1] << 1
    EXP.append(value ^ 0x11D if value >= 256 else value)
LOG = {value: power for power, value in enumerate(EXP)}


def _codewords(text):
    data = text.encode("latin-1")
    if len(data) > 32:
        raise ValueError("Version 2-L holds at most 32 bytes")
    # Byte mode, eight-bit count, data and four zero terminator bits.
    words = list(bytes.fromhex(f"4{len(data):02x}{data.hex()}0"))
    words.extend(([236, 17] * 17)[:34 - len(words)])
    # One block. Divide by the degree-ten generator from Annex A.
    generator = (251, 67, 46, 61, 118, 70, 64, 94, 32, 45)
    work = words + [0] * 10
    for i in range(34):
        if work[i]:
            for j, power in enumerate(generator, 1):
                work[i + j] ^= EXP[(LOG[work[i]] + power) % 255]
    return words + work[-10:]


def _mask(index, x, y):
    p = x * y
    return ((x + y) % 2, y % 2, x % 3, (x + y) % 3,
            (y // 2 + x // 3) % 2, p % 2 + p % 3,
            (p % 2 + p % 3) % 2, (p % 3 + x + y) % 2)[index] == 0


def _symbol(bits, mask):
    grid = [[None] * 25 for _ in range(25)]
    for i in range(25):
        grid[6][i] = grid[i][6] = 1 - i % 2
    for cx, cy in ((3, 3), (21, 3), (3, 21)):
        for y in range(max(0, cy - 4), min(25, cy + 5)):
            for x in range(max(0, cx - 4), min(25, cx + 5)):
                grid[y][x] = int(max(abs(cx - x), abs(cy - y)) not in (2, 4))
    for y in range(16, 21):
        for x in range(16, 21):
            grid[y][x] = int(max(abs(x - 18), abs(y - 18)) != 1)

    # Level L is 01. Append the BCH remainder and mask both format copies.
    header = (8 + mask) << 10
    remainder = header
    for bit in range(14, 9, -1):
        if remainder & (1 << bit):
            remainder ^= 0x537 << (bit - 10)
    fmt = header ^ remainder ^ 0x5412
    for i, y in enumerate((*range(6), 7, 8, *range(18, 25))):
        grid[y][8] = (fmt >> i) & 1
    for i, x in enumerate((*range(6), 7, *range(17, 25))):
        grid[8][x] = (fmt >> (14 - i)) & 1
    grid[17][8] = 1
    stream = iter(bits)
    upward = True
    for right in (24, 22, 20, 18, 16, 14, 12, 10, 8, 5, 3, 1):
        for y in (range(24, -1, -1) if upward else range(25)):
            for x in (right, right - 1):
                if grid[y][x] is None:
                    grid[y][x] = int(next(stream)) ^ _mask(mask, x, y)
        upward = not upward
    return grid


def _penalty(grid):
    score = 0
    for line in [*grid, *zip(*grid)]:
        for _, run in groupby(line):
            length = len(list(run))
            if length >= 5:
                score += length - 2
        # Count finder-like runs with at least four light modules on one side.
        padded = "0000" + "".join(map(str, line)) + "0000"
        for i in range(len(padded) - 10):
            if padded[i:i + 11] in ("00001011101", "10111010000"):
                score += 40
    for a, b in zip(grid, grid[1:]):
        for x in range(24):
            if a[x] == b[x] == a[x + 1] == b[x + 1]:
                score += 3
    return score + 10 * (abs(20 * sum(map(sum, grid)) - 6250) // 625)


def encode(text):
    """Return 25 rows, with a one for each dark square."""
    bits = "".join(f"{word:08b}" for word in _codewords(text)) + "0000000"
    return min((_symbol(bits, mask) for mask in range(8)), key=_penalty)


def _read_format(rows):
    # Read each complete copy, most significant bit first. Reject even repairable damage.
    n = len(rows)
    first = rows[8][:6] + rows[8][7:9] + [rows[i][8] for i in (7, 5, 4, 3, 2, 1, 0)]
    second = [rows[i][8] for i in range(n - 1, n - 8, -1)] + rows[8][-8:]
    if first != second:
        raise ValueError("QR format copies differ")
    value = int("".join(map(str, first)), 2)
    # ISO/IEC 18004 Annex C. The 1-M example uses mask 010.
    formats = (0x77C4, 0x72F3, 0x7DAA, 0x789D, 0x662F, 0x6318, 0x6C41, 0x6976)
    if n == 21 and value == 0x5E7C:
        return 2
    if n == 25 and value in formats:
        return formats.index(value)
    raise ValueError("Invalid QR format or level")


def _read_bits(rows, mask):
    n = len(rows)
    bits = []
    # Traverse pairs from the lower right, omitting column 6 and the fixed regions.
    columns = [x for x in reversed(range(n)) if x != 6]
    for pair in range(0, len(columns), 2):
        for row in range(n):
            y = row if pair % 4 else n - 1 - row
            for x in columns[pair:pair + 2]:
                if y == 6 or (y <= 8 and (x <= 8 or x >= n - 8)) or (x <= 8 and y >= n - 8):
                    continue
                if n == 25 and 16 <= x <= 20 and 16 <= y <= 20:
                    continue
                product = y * x
                flip = (y % 2 == x % 2, y % 2 == 0, x % 3 == 0, (y + x) % 3 == 0,
                        y // 2 % 2 == x // 3 % 2, product % 6 == 0,
                        product % 6 in (0, 1, 2), (y + x) % 2 == product % 3 % 2)
                bits.append(str(rows[y][x] ^ flip[mask]))
    return "".join(bits)


def _check_patterns(rows):
    n = len(rows)
    for left, top in ((0, 0), (n - 7, 0), (0, n - 7)):
        for y in range(max(0, top - 1), min(top + 8, n)):
            for x in range(max(0, left - 1), min(left + 8, n)):
                i, j = y - top, x - left
                dark = (0 <= i <= 6 and 0 <= j <= 6 and
                        (i in (0, 6) or j in (0, 6) or (2 <= i <= 4 and 2 <= j <= 4)))
                if rows[y][x] != dark:
                    raise ValueError("Invalid finder or orientation")
    for i in range(8, n - 8):
        if not rows[i][6] == rows[6][i] == (i % 2 == 0):
            raise ValueError("Invalid timing pattern")
    if rows[n - 8][8] != 1:
        raise ValueError("Missing fixed dark square")
    if n == 25:
        alignment = ("11111", "10001", "10101", "10001", "11111")
        for y, expected in enumerate(alignment, 16):
            if rows[y][16:21] != list(map(int, expected)):
                raise ValueError("Invalid alignment pattern")


def decode(symbol):
    """Check a pristine 2-L byte stamp or the 1-M numeric example, without repair."""
    rows = [list(map(int, row)) for row in symbol]
    n = len(rows)
    if n not in (21, 25) or any(len(row) != n or set(row) - {0, 1} for row in rows):
        raise ValueError("Invalid QR matrix")
    _check_patterns(rows)
    bits = _read_bits(rows, _read_format(rows))
    if n == 25:
        if bits[352:] != "0000000":
            raise ValueError("Invalid remainder bits")
        bits = bits[:352]
    # Both symbols have one block with ten check bytes. Evaluate it at all ten roots.
    words = [int(bits[i:i + 8], 2) for i in range(0, len(bits), 8)]
    for root in range(10):
        syndrome = 0
        for word in words:
            if syndrome:
                syndrome = EXP[(LOG[syndrome] + root) % 255]
            syndrome ^= word
        if syndrome:
            raise ValueError("QR parity check failed")
    if n == 25 and bits[:4] == "0100":
        count = int(bits[4:12], 2)
        if count > 32:
            raise ValueError("Invalid byte count")
        return bytes(int(bits[i:i + 8], 2) for i in range(12, 12 + 8 * count, 8)).decode("latin-1")
    if n == 21 and bits[:4] == "0001":
        count = int(bits[4:14], 2)
        if count > 34:
            raise ValueError("Invalid digit count")
        digits = ""
        pos = 14
        while count:
            size = min(count, 3)
            end = pos + 3 * size + 1
            digits += str(int(bits[pos:end], 2)).zfill(size)
            pos = end
            count -= size
        return digits
    raise ValueError("Unexpected QR mode")


class ReaderTest(unittest.TestCase):
    # ISO/IEC 18004:2015, Annex I.2, steps 2-6. Numeric 1-M, mask 010.
    # The fixed matrix keeps the reader test independent of the egg encoder.
    EXAMPLE = """
        111111100101101111111
        100000100111101000001
        101110101000001011101
        101110101100001011101
        101110101011101011101
        100000101000101000001
        111111101010101111111
        000000001001100000000
        101111100100101111100
        000101011010100101100
        001000110101010011111
        000010000100000111100
        000111111001010010000
        000000001011111001100
        111111100110101100000
        100000101011111000101
        101110101000100101100
        101110101100100100000
        101110101011010010100
        100000100000000110110
        111111101111010010100
    """

    def test_standard_example(self):
        symbol = [list(map(int, row)) for row in self.EXAMPLE.split()]
        self.assertEqual("01234567", decode(symbol))

    def test_changed_format_square(self):
        for y, x in ((0, 8), (8, 20)):
            symbol = [list(map(int, row)) for row in self.EXAMPLE.split()]
            self.assertEqual("01234567", decode(symbol))
            symbol[y][x] ^= 1
            with self.assertRaisesRegex(ValueError, "format"):
                decode(symbol)


if __name__ == "__main__":
    unittest.main()
