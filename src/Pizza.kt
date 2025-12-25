import kotlin.math.roundToInt

// Интерфейсы
interface CoffeeOffer {
    fun offerCoffee(): Boolean
}

interface CheckDiscount {
    fun offerDiscount(): Boolean
}

interface SauceOffer {
    fun offerSauce(): String?
}

// Абстрактный класс пиццерии
abstract class PizzaCity(val cityName: String, private val prices: Map<String, Double>) {
    // Защищенные свойства для статистики
    protected val pizzaSales = mutableMapOf<String, Int>()
    protected var totalRevenue = 0.0
    protected var pizzasSold = 0

    // Свойства для учета дополнительных услуг
    protected var coffeeSold = 0
    protected var coffeeRevenue = 0.0
    protected var checksShown = 0
    protected var totalDiscounts = 0.0
    protected val saucesSold = mutableMapOf<String, Int>()
    protected var sauceRevenue = 0.0
    protected val coffeeWithPizza = mutableMapOf<String, Int>()
    protected var ordersWithoutCoffee = 0
    protected var ordersWithoutCheck = 0

    abstract fun showMenu()
    abstract fun processOrder(pizzaName: String)
    abstract fun showStatistics()

    // Публичные методы для доступа извне
    fun getPizzaPrice(pizzaName: String): Double {
        return prices[pizzaName] ?: 0.0
    }

    fun getMenuPizzas(): List<String> {
        return prices.keys.toList()
    }

    protected fun addSale(pizzaName: String, price: Double) {
        pizzaSales[pizzaName] = pizzaSales.getOrDefault(pizzaName, 0) + 1
        pizzasSold++
        totalRevenue += price
    }
}

// Пиццерия в Санкт-Петербурге - только кофе
class PizzaSPB(city: String = "Санкт-Петербург", prices: Map<String, Double>)
    : PizzaCity(city, prices), CoffeeOffer {

    override fun showMenu() {
        println("\n=== Меню пиццерии в $cityName ===")
        println("Доступные пиццы:")
        getMenuPizzas().forEach { pizza ->
            println("  $pizza - ${getPizzaPrice(pizza)} руб.")
        }
        println("\nДополнительно: кофе к пицце - 150 руб.")
    }

    override fun processOrder(pizzaName: String) {
        val pizzaPrice = getPizzaPrice(pizzaName)
        if (pizzaPrice == 0.0) {
            println("Ошибка: такой пиццы нет в меню!")
            return
        }

        var orderTotal = pizzaPrice

        // Предложение кофе
        if (offerCoffee()) {
            orderTotal += 150.0
            coffeeSold++
            coffeeRevenue += 150.0
            coffeeWithPizza[pizzaName] = coffeeWithPizza.getOrDefault(pizzaName, 0) + 1
            println("Кофе добавлен к заказу (+150 руб.)")
        } else {
            ordersWithoutCoffee++
        }

        addSale(pizzaName, orderTotal)
        println("Заказ оформлен! Итоговая сумма: ${orderTotal} руб.")
    }

    override fun offerCoffee(): Boolean {
        println("\nХотите добавить кофе к пицце за 150 руб.? (да/нет)")
        return when (readln().lowercase()) {
            "да" -> true
            else -> false
        }
    }

    override fun showStatistics() {
        println("\n=== Статистика пиццерии в $cityName ===")
        println("Всего продано пицц: $pizzasSold")
        println("Выручка за пиццы: ${"%.2f".format(totalRevenue - coffeeRevenue)} руб.")

        // Статистика по кофе (только для этой пиццерии)
        println("\n--- Статистика по кофе ---")
        println("Продано кофе: $coffeeSold")
        println("Выручка за кофе: ${"%.2f".format(coffeeRevenue)} руб.")

        // 5. Процентное соотношение покупки кофе
        if (pizzasSold > 0) {
            val withCoffeePercent = (coffeeSold.toDouble() / pizzasSold * 100).roundToInt()
            val withoutCoffeePercent = 100 - withCoffeePercent
            println("Заказов с кофе: $withCoffeePercent%")
            println("Заказов без кофе: $withoutCoffeePercent%")
        }

        // 6. Статистика по пиццам с кофе
        if (coffeeWithPizza.isNotEmpty()) {
            println("\nКофе покупали к пиццам:")
            coffeeWithPizza.forEach { (pizza, count) ->
                val totalPizzaSales = pizzaSales[pizza] ?: 0
                val percent = if (totalPizzaSales > 0) (count.toDouble() / totalPizzaSales * 100).roundToInt() else 0
                println("  $pizza: $count раз ($percent% от продаж этой пиццы)")
            }
        }

        // 3. Общая выручка с учетом всего
        println("\nОбщая выручка (пиццы + кофе): ${"%.2f".format(totalRevenue)} руб.")

        if (pizzasSold > 0) {
            val averageCheck = totalRevenue / pizzasSold
            println("Средний чек: ${"%.2f".format(averageCheck)} руб.")
        }
    }
}

// Пиццерия в Москве - только скидка за чек
class PizzaMoscow(city: String = "Москва", prices: Map<String, Double>)
    : PizzaCity(city, prices), CheckDiscount {

    override fun showMenu() {
        println("\n=== Меню пиццерии в $cityName ===")
        println("Доступные пиццы:")
        getMenuPizzas().forEach { pizza ->
            println("  $pizza - ${getPizzaPrice(pizza)} руб.")
        }
        println("\nДополнительно: скидка 50 руб. при показе фотографии чека")
    }

    override fun processOrder(pizzaName: String) {
        val pizzaPrice = getPizzaPrice(pizzaName)
        if (pizzaPrice == 0.0) {
            println("Ошибка: такой пиццы нет в меню!")
            return
        }

        var orderTotal = pizzaPrice
        var discount = 0.0

        // Предложение скидки за чек
        if (offerDiscount()) {
            discount = 50.0
            orderTotal -= discount
            checksShown++
            totalDiscounts += discount
            println("Применена скидка 50 руб. за показ чека!")
        } else {
            ordersWithoutCheck++
        }

        addSale(pizzaName, orderTotal)
        println("Заказ оформлен! Итоговая сумма: ${orderTotal} руб.")
    }

    override fun offerDiscount(): Boolean {
        println("\nХотите получить скидку 50 руб., показав фотографию чека? (да/нет)")
        return when (readln().lowercase()) {
            "да" -> true
            else -> false
        }
    }

    override fun showStatistics() {
        println("\n=== Статистика пиццерии в $cityName ===")
        println("Всего продано пицц: $pizzasSold")
        println("Выручка за пиццы (без учета скидок): ${"%.2f".format(totalRevenue + totalDiscounts)} руб.")

        // 1. Статистика по показанным чекам и скидкам
        println("\n--- Статистика по скидкам ---")
        println("Показано чеков: $checksShown")
        println("Общая сумма скидок: ${"%.2f".format(totalDiscounts)} руб.")

        // 4. Процентное соотношение показа чеков
        if (pizzasSold > 0) {
            val withCheckPercent = (checksShown.toDouble() / pizzasSold * 100).roundToInt()
            val withoutCheckPercent = 100 - withCheckPercent
            println("Заказов со скидкой: $withCheckPercent%")
            println("Заказов без скидки: $withoutCheckPercent%")
        }

        // 3. Общая выручка с учетом скидок
        println("\nИтоговая выручка (с учетом скидок): ${"%.2f".format(totalRevenue)} руб.")

        if (pizzasSold > 0) {
            val averageCheck = totalRevenue / pizzasSold
            println("Средний чек: ${"%.2f".format(averageCheck)} руб.")
        }
    }
}

// Пиццерия в Казани - кофе, скидка и соусы
class PizzaKazan(city: String = "Казань", prices: Map<String, Double>)
    : PizzaCity(city, prices), CoffeeOffer, CheckDiscount, SauceOffer {

    private val saucePrices = mapOf(
        "чесночный" to 50.0,
        "барбекю" to 70.0
    )

    override fun showMenu() {
        println("\n=== Меню пиццерии в $cityName ===")
        println("Доступные пиццы:")
        getMenuPizzas().forEach { pizza ->
            println("  $pizza - ${getPizzaPrice(pizza)} руб.")
        }
        println("\nДополнительные услуги:")
        println("  • Кофе к пицце: 150 руб.")
        println("  • Скидка 50 руб. при показе фотографии чека")
        println("  • Соусы: чесночный - 50 руб., барбекю - 70 руб.")
    }

    override fun processOrder(pizzaName: String) {
        val pizzaPrice = getPizzaPrice(pizzaName)
        if (pizzaPrice == 0.0) {
            println("Ошибка: такой пиццы нет в меню!")
            return
        }

        var orderTotal = pizzaPrice
        var discount = 0.0

        // Предложение скидки за чек
        if (offerDiscount()) {
            discount = 50.0
            orderTotal -= discount
            checksShown++
            totalDiscounts += discount
            println("Применена скидка 50 руб. за показ чека!")
        } else {
            ordersWithoutCheck++
        }

        // Предложение кофе
        if (offerCoffee()) {
            orderTotal += 150.0
            coffeeSold++
            coffeeRevenue += 150.0
            coffeeWithPizza[pizzaName] = coffeeWithPizza.getOrDefault(pizzaName, 0) + 1
            println("Кофе добавлен к заказу (+150 руб.)")
        } else {
            ordersWithoutCoffee++
        }

        // Предложение соуса
        val chosenSauce = offerSauce()
        if (chosenSauce != null) {
            val saucePrice = saucePrices[chosenSauce] ?: 0.0
            orderTotal += saucePrice
            saucesSold[chosenSauce] = saucesSold.getOrDefault(chosenSauce, 0) + 1
            sauceRevenue += saucePrice
            println("Добавлен соус '$chosenSauce' (+${saucePrice} руб.)")
        }

        addSale(pizzaName, orderTotal)
        println("Заказ оформлен! Итоговая сумма: ${orderTotal} руб.")
    }

    override fun offerCoffee(): Boolean {
        println("\nХотите добавить кофе к пицце за 150 руб.? (да/нет)")
        return when (readln().lowercase()) {
            "да" -> true
            else -> false
        }
    }

    override fun offerDiscount(): Boolean {
        println("\nХотите получить скидку 50 руб., показав фотографию чека? (да/нет)")
        return when (readln().lowercase()) {
            "да" -> true
            else -> false
        }
    }

    override fun offerSauce(): String? {
        println("\nХотите добавить соус к пицце? (да/нет)")
        val answer = readln().lowercase()
        if (answer != "да") return null

        println("Доступные соусы:")
        saucePrices.forEach { (name, price) ->
            println("  $name - ${price} руб.")
        }

        print("Введите название соуса: ")
        val sauce = readln().lowercase()

        return if (sauce in saucePrices.keys) {
            sauce
        } else {
            println("Ошибка: такого соуса нет в меню")
            null
        }
    }

    override fun showStatistics() {
        println("\n=== Статистика пиццерии в $cityName ===")
        println("Всего продано пицц: $pizzasSold")

        // Выручка только за пиццы (без доп. услуг и скидок)
        val pizzaOnlyRevenue = totalRevenue - coffeeRevenue - sauceRevenue + totalDiscounts
        println("Выручка только за пиццы: ${"%.2f".format(pizzaOnlyRevenue)} руб.")

        // 2. Статистика по кофе (если продавали)
        if (coffeeSold > 0) {
            println("\n--- Статистика по кофе ---")
            println("Продано кофе: $coffeeSold")
            println("Выручка за кофе: ${"%.2f".format(coffeeRevenue)} руб.")

            // 5. Процентное соотношение покупки кофе
            if (pizzasSold > 0) {
                val withCoffeePercent = (coffeeSold.toDouble() / pizzasSold * 100).roundToInt()
                val withoutCoffeePercent = 100 - withCoffeePercent
                println("Заказов с кофе: $withCoffeePercent%")
                println("Заказов без кофе: $withoutCoffeePercent%")
            }

            // 6. Статистика по пиццам с кофе
            if (coffeeWithPizza.isNotEmpty()) {
                println("\nКофе покупали к пиццам:")
                coffeeWithPizza.forEach { (pizza, count) ->
                    val totalPizzaSales = pizzaSales[pizza] ?: 0
                    val percent = if (totalPizzaSales > 0) (count.toDouble() / totalPizzaSales * 100).roundToInt() else 0
                    println("  $pizza: $count раз ($percent% от продаж этой пиццы)")
                }
            }
        }

        // 1. Статистика по показанным чекам (если были)
        if (checksShown > 0) {
            println("\n--- Статистика по скидкам ---")
            println("Показано чеков: $checksShown")
            println("Общая сумма скидок: ${"%.2f".format(totalDiscounts)} руб.")

            // 4. Процентное соотношение показа чеков
            if (pizzasSold > 0) {
                val withCheckPercent = (checksShown.toDouble() / pizzasSold * 100).roundToInt()
                val withoutCheckPercent = 100 - withCheckPercent
                println("Заказов со скидкой: $withCheckPercent%")
                println("Заказов без скидки: $withoutCheckPercent%")
            }
        }

        // 9. Статистика по соусам (если продавали)
        if (saucesSold.isNotEmpty()) {
            println("\n--- Статистика по соусам ---")
            saucesSold.forEach { (sauce, count) ->
                val price = saucePrices[sauce] ?: 0.0
                val revenue = price * count
                println("  $sauce: $count шт., выручка: ${"%.2f".format(revenue)} руб.")
            }
            println("Общая выручка за соусы: ${"%.2f".format(sauceRevenue)} руб.")
        }

        // 3. и 9. Итоговая выручка с учетом всего
        println("\nИтоговая выручка (пиццы + кофе + соусы - скидки): ${"%.2f".format(totalRevenue)} руб.")

        if (pizzasSold > 0) {
            val averageCheck = totalRevenue / pizzasSold
            println("Средний чек: ${"%.2f".format(averageCheck)} руб.")
        }
    }
}

fun main() {
    // Цены для разных городов
    val spbPrices = mapOf(
        "Маргарита" to 450.0,
        "Пепперони" to 550.0,
        "4 сыра" to 600.0,
        "Гавайская" to 500.0
    )

    val moscowPrices = mapOf(
        "Маргарита" to 500.0,
        "Пепперони" to 650.0,
        "4 сыра" to 700.0,
        "Гавайская" to 550.0
    )

    val kazanPrices = mapOf(
        "Маргарита" to 400.0,
        "Пепперони" to 500.0,
        "4 сыра" to 550.0,
        "Гавайская" to 450.0,
        "Мясная" to 600.0
    )

    // Создаем пиццерии
    val spbPizzeria = PizzaSPB("Санкт-Петербург", spbPrices)
    val moscowPizzeria = PizzaMoscow("Москва", moscowPrices)
    val kazanPizzeria = PizzaKazan("Казань", kazanPrices)

    val allPizzerias = listOf(spbPizzeria, moscowPizzeria, kazanPizzeria)

    println("=== СЕТЬ ПИЦЦЕРИЙ ===")

    while (true) {
        println("\nГлавное меню:")
        println("1. Выбрать город для заказа")
        println("2. Посмотреть статистику по всем пиццериям")
        println("3. Выйти из программы")
        print("Ваш выбор: ")

        val choice = readln()

        when (choice) {
            "1" -> {
                println("\nВыберите город:")
                for (i in allPizzerias.indices) {
                    println("${i + 1}. ${allPizzerias[i].cityName}")
                }
                print("Введите номер: ")

                val cityChoice = readln().toIntOrNull()
                if (cityChoice != null && cityChoice in 1..allPizzerias.size) {
                    val selectedPizzeria = allPizzerias[cityChoice - 1]
                    showPizzeriaMenu(selectedPizzeria)
                } else {
                    println("Ошибка: неверный номер города!")
                }
            }

            "2" -> {
                println("\n=== ОБЩАЯ СТАТИСТИКА ПО СЕТИ ===")
                for (pizzeria in allPizzerias) {
                    pizzeria.showStatistics()
                    println("=".repeat(50))
                }
            }

            "3" -> {
                println("Спасибо за использование нашей программы! До свидания!")
                break
            }

            else -> {
                println("Ошибка: неверный выбор!")
            }
        }
    }
}

fun showPizzeriaMenu(pizzeria: PizzaCity) {
    while (true) {
        pizzeria.showMenu()
        val pizzas = pizzeria.getMenuPizzas()

        println("\n0. Вернуться в главное меню")
        for (i in pizzas.indices) {
            val pizza = pizzas[i]
            val price = pizzeria.getPizzaPrice(pizza)
            println("${i + 1}. $pizza - ${price} руб.")
        }

        print("Выберите пиццу: ")
        val choice = readln().toIntOrNull()

        when {
            choice == 0 -> {
                println("Возвращаемся в главное меню...")
                break
            }

            choice != null && choice in 1..pizzas.size -> {
                val selectedPizza = pizzas[choice - 1]
                pizzeria.processOrder(selectedPizza)

                println("\nНажмите Enter для продолжения...")
                readln()
            }

            else -> {
                println("Ошибка: неверный выбор пиццы!")
            }
        }
    }
}