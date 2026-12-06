private fun askCell(): Cell? {
    val parts = readlnOrNull()?.trim()?.split(Regex("\\s+")) ?: return null
    if (parts.size != 2) return null
    val row = parts[0].toIntOrNull() ?: return null
    val col = parts[1].toIntOrNull() ?: return null
    return Cell(row, col)
}

private fun resultText(result: ShotResult): String = when (result) {
    ShotResult.Miss -> "Промах"
    ShotResult.Hit -> "Ранен"
    is ShotResult.Sunk -> "Убит (${result.cells.size} палуб)"
    ShotResult.AlreadyShot -> "Сюда уже стреляли"
    ShotResult.OutOfBounds -> "Клетка вне поля"
}

private fun reportFromHuman(actual: ShotResult): ShotResult {
    // В учебной версии компьютер хранит поле игрока и проверяет честность ответа.
    // В версии с бумажным полем проверку потребуется отключить.
    while (true) {
        print("Сообщите результат компьютеру: м — мимо, р — ранен, у — убит: ")
        val answer = readlnOrNull()?.trim()?.lowercase() ?: return actual
        val expected = when (actual) {
            ShotResult.Miss -> "м"
            ShotResult.Hit -> "р"
            is ShotResult.Sunk -> "у"
            else -> return actual
        }
        if (answer == expected) return actual
        println("Ответ не совпадает с вашим полем. Проверьте клетки и повторите.")
    }
}

fun runAiAndPlacementTests() {
    val target = Player("Тест")
    check(target.placeShipResult(Cell(4, 2), 2, true) == ShipPlacementResult.Success)
    check(target.placeShipResult(Cell(4, 3), 1, true) == ShipPlacementResult.TouchingShip)
    check(target.placeShipResult(Cell(0, 9), 2, true) == ShipPlacementResult.OutOfBounds)
    check(target.placeShipResult(Cell(5, 0), 5, true) == ShipPlacementResult.InvalidSize)

    val ai = SmartAI()
    val r1 = target.shoot(Cell(4, 2))
    ai.onShotResult(Cell(4, 2), r1)
    check(r1 == ShotResult.Hit)
    check(ai.isForbidden(Cell(3, 1)))
    check(ai.isForbidden(Cell(5, 3)))

    val r2 = target.shoot(Cell(4, 3))
    ai.onShotResult(Cell(4, 3), r2)
    check(r2 is ShotResult.Sunk && r2.cells.size == 2)
    check(ai.isForbidden(Cell(3, 2)))
    check(ai.isForbidden(Cell(3, 3)))
    check(ai.isForbidden(Cell(4, 1)))
    check(ai.isForbidden(Cell(4, 4)))
    check(ai.isForbidden(Cell(5, 2)))
    check(ai.isForbidden(Cell(5, 3)))
}

fun main() {
    runAiAndPlacementTests()

    val human = Player("Вы")
    val computer = Player("Компьютер")
    val ai = SmartAI()
    printRules()

    println("Как вы хотите расставить корабли?")
    println("1 - Вручную")
    println("2 - Автоматически")
    print("Ваш выбор (1 или 2): ")
    var choice = readlnOrNull()?.trim() ?: "1"
    while (choice != "1" && choice != "2") {
        print("Ошибка. Введите 1 или 2: ")
        choice = readlnOrNull()?.trim() ?: "1"
    }
    if (choice == "1") {
        placePlayerShips(human)
    } else {
        placePlayerShipsAuto(human)
    }

    placeEnemyShips(computer)
    println("Введите 'debug' вместо координат, чтобы показать/скрыть корабли противника.")

    var humanTurn = true
    var debug = false
    while (human.hasShips() && computer.hasShips()) {
        printBothFields(human, computer, debug = debug)
        println(ai.diagnostics())
        if (humanTurn) {
            print("Ваш выстрел (строка столбец) или 'debug': ")
            val rawInput = readlnOrNull()?.trim() ?: continue
            if (rawInput.lowercase() == "debug") {
                debug = !debug
                println("Режим отладки (debug): ${if (debug) "ВКЛ" else "ВЫКЛ"}")
                continue
            }
            val parts = rawInput.split(Regex("\\s+"))
            if (parts.size != 2) {
                println("Введите два целых числа или 'debug'.")
                continue
            }
            val row = parts[0].toIntOrNull()
            val col = parts[1].toIntOrNull()
            if (row == null || col == null) {
                println("Введите два целых числа.")
                continue
            }
            val result = computer.shoot(Cell(row, col))
            println(resultText(result))
            if (result == ShotResult.Miss) humanTurn = false
        } else {
            val cell = ai.chooseShot() ?: error("Нет доступных клеток для выстрела")
            println("Компьютер стреляет в ${cell.row} ${cell.col}")
            val actual = human.shoot(cell)
            val reported = reportFromHuman(actual)
            ai.onShotResult(cell, reported)
            println("Компьютер: ${resultText(reported)}")
            if (reported == ShotResult.Miss) humanTurn = true
        }
    }
    printBothFields(human, computer, debug = true)
    println(if (human.hasShips()) "Вы победили!" else "Победил компьютер!")
    println(human.status())
    println(computer.status())
}