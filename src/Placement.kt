import kotlin.random.Random

fun placePlayerShips(player: Player) {
    for ((index, size) in FLEET.withIndex()) {
        while (true) {
            println("\nКорабль ${index + 1}/${FLEET.size}: $size палуб(ы)")
            printField(player, false)
            println(
                if (size == 1) "Введите строку и столбец: 4 2"
                else "Введите строку, столбец и направление: 4 2 h (вправо) или 4 2 v (вниз)"
            )
            val parts = readlnOrNull()?.trim()?.split(Regex("\\s+")) ?: return
            val expected = if (size == 1) 2 else 3
            if (parts.size != expected) {
                println("Нужно $expected элемента(ов). Попробуйте снова.")
                continue
            }
            val row = parts[0].toIntOrNull()
            val col = parts[1].toIntOrNull()
            val direction = if (size == 1) "h" else parts[2].lowercase()
            if (row == null || col == null || direction !in listOf("h", "v")) {
                println("Некорректные координаты или направление.")
                continue
            }
            when (player.placeShipResult(Cell(row, col), size, direction == "h")) {
                ShipPlacementResult.Success -> break
                ShipPlacementResult.OutOfBounds -> println("Нельзя разместить: выход за пределы поля.")
                ShipPlacementResult.TouchingShip -> println("Нельзя разместить: пересечение или касание другого корабля.")
                ShipPlacementResult.InvalidSize -> println("Недопустимый размер корабля.")
            }
        }
    }
    println("Ваш флот готов!")
    printField(player, false)
}

fun placePlayerShipsAuto(player: Player) {
    val maxAttempts = 1000
    var attempt = 0
    var index = 0
    while (index < FLEET.size) {
        val size = FLEET[index]
        val start = Cell(Random.nextInt(0, FIELD_SIZE), Random.nextInt(0, FIELD_SIZE))
        val horizontal = Random.nextBoolean()
        if (player.placeShip(start, size, horizontal)) {
            index++
            attempt = 0
        } else {
            attempt++
            if (attempt > maxAttempts) {
                player.reset()
                index = 0
                attempt = 0
            }
        }
    }
    println("Ваши корабли расставлены автоматически!")
    printField(player, false)
}

fun placeEnemyShips(enemy: Player) {
    repeat(1000) {
        enemy.reset()
        val successful = FLEET.shuffled().all { size ->
            val choices = (0 until FIELD_SIZE).flatMap { r ->
                (0 until FIELD_SIZE).flatMap { c ->
                    listOf(Cell(r, c) to true, Cell(r, c) to false)
                }
            }.shuffled()
            choices.any { (start, horizontal) -> enemy.placeShip(start, size, horizontal) }
        }
        if (successful) {
            println("Компьютер расставил корабли.")
            return
        }
    }
    error("Не удалось расставить флот компьютера")
}