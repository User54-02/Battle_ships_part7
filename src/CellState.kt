enum class CellState(val symbol: Char) {
    EMPTY('.'), SHIP('#'), HIT('X'), MISS('O'), SUNK('X');

    fun toChar(): Char = symbol
}