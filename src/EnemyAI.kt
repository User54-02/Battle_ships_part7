import kotlin.random.Random

// Общий интерфейс стреляющего ИИ
interface Shooter {
    fun chooseShot(): Cell?
}

// Случайный ИИ по доступным ещё не обстрелянным клеткам.
class RandomAI : Shooter {
    private val fired = mutableSetOf<Cell>()

    override fun chooseShot(): Cell? {
        val candidates = allCells().filter { it !in fired }
        return if (candidates.isEmpty()) null else candidates.random(Random)
    }

    fun onShotResult(cell: Cell, result: ShotResult) {
        when (result) {
            ShotResult.Miss, ShotResult.Hit, is ShotResult.Sunk, ShotResult.AlreadyShot -> fired.add(cell)
            ShotResult.OutOfBounds -> Unit
        }
    }

    fun reset() {
        fired.clear()
    }

    private fun allCells(): List<Cell> = (0 until FIELD_SIZE).flatMap { r ->
        (0 until FIELD_SIZE).map { c -> Cell(r, c) }
    }
}

/** ИИ видит только ответы о выстрелах, но не скрытые корабли. */
class SmartAI : Shooter {
    private val fired = mutableSetOf<Cell>()
    private val forbidden = mutableSetOf<Cell>()
    private val wounded = mutableListOf<Cell>()

    fun availableCount(): Int = allCells().count { it !in fired && it !in forbidden }
    fun forbiddenCount(): Int = forbidden.size
    fun diagnostics(): String = "ИИ диагностика: доступных клеток=${availableCount()}, запрещённых=${forbiddenCount()}"

    override fun chooseShot(): Cell? {
        val candidates = allCells().filter { it !in fired && it !in forbidden }
        if (candidates.isEmpty()) return null
        if (wounded.isNotEmpty()) {
            val hunt = huntCandidates().filter { it in candidates }
            if (hunt.isNotEmpty()) return hunt.first()
        }
        // Шахматный поиск: корабли длиной >= 2 пересекают обе чётности.
        val checkerboard = candidates.filter { (it.row + it.col) % 2 == 0 }
        return (checkerboard.ifEmpty { candidates }).random(Random)
    }

    private fun huntCandidates(): List<Cell> {
        if (wounded.size == 1) {
            val first = wounded.first()
            return Direction.entries.map { Cell(first.row + it.dr, first.col + it.dc) }
        }
        val sameRow = wounded.all { it.row == wounded.first().row }
        val sameCol = wounded.all { it.col == wounded.first().col }
        return when {
            sameRow -> {
                val row = wounded.first().row
                listOf(
                    Cell(row, wounded.maxOf { it.col } + 1),
                    Cell(row, wounded.minOf { it.col } - 1)
                )
            }
            sameCol -> {
                val col = wounded.first().col
                listOf(
                    Cell(wounded.maxOf { it.row } + 1, col),
                    Cell(wounded.minOf { it.row } - 1, col)
                )
            }
            else -> emptyList()
        }
    }

    fun onShotResult(cell: Cell, result: ShotResult) {
        when (result) {
            ShotResult.Miss -> fired.add(cell)
            ShotResult.Hit -> {
                fired.add(cell)
                wounded.add(cell)
                // Диагонали раненой палубы не могут содержать другой корабль.
                neighborsIncludingDiagonals(cell)
                    .filter { it.row != cell.row && it.col != cell.col }
                    .forEach { forbidden.add(it) }
            }
            is ShotResult.Sunk -> {
                fired.add(cell)
                // Все клетки вокруг потопленного корабля заведомо пусты.
                result.cells.flatMap(::neighborsIncludingDiagonals)
                    .filter { it.isInside() }
                    .forEach { forbidden.add(it) }
                wounded.removeAll(result.cells.toSet())
            }
            ShotResult.AlreadyShot, ShotResult.OutOfBounds -> Unit
        }
    }

    fun isForbidden(cell: Cell): Boolean = cell in forbidden
    fun reset() { fired.clear(); forbidden.clear(); wounded.clear() }
    private fun allCells(): List<Cell> = (0 until FIELD_SIZE).flatMap { r ->
        (0 until FIELD_SIZE).map { c -> Cell(r, c) }
    }
}

typealias EnemyAI = SmartAI