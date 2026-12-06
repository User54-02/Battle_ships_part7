data class Cell(val row: Int, val col: Int) {
    fun isInside(): Boolean = row in 0 until FIELD_SIZE && col in 0 until FIELD_SIZE
}

const val FIELD_SIZE = 10
val FLEET = listOf(4, 3, 3, 2, 2, 2, 1, 1, 1, 1)

enum class Direction(val dr: Int, val dc: Int) {
    UP(-1, 0), DOWN(1, 0), LEFT(0, -1), RIGHT(0, 1)
}