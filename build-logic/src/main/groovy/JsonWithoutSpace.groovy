/** Leaves out the white space of a JSON file that is outside its strings. No value changes. */
class JsonWithoutSpace extends FilterReader {
    private boolean inString
    private boolean escaped

    JsonWithoutSpace(Reader reader) {
        super(reader)
    }

    @Override
    int read() {
        int c = super.read()
        while (!inString && (c == 32 || c == 9 || c == 10 || c == 13)) {
            c = super.read()
        }
        if (escaped) {
            escaped = false
        } else if (inString && c == 92) {
            escaped = true
        } else if (c == 34) {
            inString = !inString
        }
        return c
    }

    @Override
    int read(char[] buffer, int offset, int length) {
        int count = 0
        int c
        while (count < length && (c = read()) != -1) {
            buffer[offset + count++] = (char) c
        }
        return count == 0 && length > 0 ? -1 : count
    }
}
