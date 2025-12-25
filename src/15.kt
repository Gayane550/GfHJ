import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Document
import org.w3c.dom.Element

// ========== ENUMS ==========
enum class OrderStatus { NEW, PROCESSING, SHIPPED, DELIVERED, CANCELLED }
enum class LoyaltyLevel { BRONZE, SILVER, GOLD, PLATINUM }

// ========== DATA CLASSES ==========
data class Product(
    val id: Int,
    val name: String,
    val category: String,
    val price: Double,
    val weight: Int? = null,
    val inStock: Int
)

data class Customer(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val email: String,
    val loyaltyLevel: LoyaltyLevel
)

data class OrderItem(
    val product: Product,
    val quantity: Int,
    val discount: Double
) {
    fun calculateItemTotal(): Double {
        val priceWithDiscount = product.price * (1 - discount / 100)
        return priceWithDiscount * quantity
    }
}

data class Order(
    val id: Int,
    val customer: Customer,
    val orderDate: LocalDate,
    val items: List<OrderItem>,
    val status: OrderStatus,
    val deliveryAddress: String
) {
    fun getTotalAmount(): Double = items.sumOf { it.calculateItemTotal() }
    fun containsCategory(category: String): Boolean =
        items.any { it.product.category.equals(category, ignoreCase = true) }
}

data class OrderStatistics(
    val totalOrders: Int,
    val totalRevenue: Double,
    val averageOrderValue: Double,
    val ordersByStatus: Map<OrderStatus, Int>,
    val mostPopularProduct: Product?,
    val revenueByMonth: Map<String, Double>
)

// ========== XML READER ==========
class XmlOrderReader {
    fun readOrders(filePath: String): List<Order> {
        val file = File(filePath)
        if (!file.exists()) throw IllegalArgumentException("Файл не найден: $filePath")

        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.parse(file)
        document.documentElement.normalize()

        val orders = mutableListOf<Order>()
        val orderNodes = document.getElementsByTagName("order")

        for (i in 0 until orderNodes.length) {
            orders.add(parseOrder(orderNodes.item(i) as Element))
        }

        return orders
    }

    private fun parseOrder(element: Element): Order {
        val id = element.getAttribute("id").toInt()
        val customer = parseCustomer(element.getElementsByTagName("customer").item(0) as Element)
        val orderDate = LocalDate.parse(getText(element, "orderDate"))
        val status = OrderStatus.valueOf(getText(element, "status"))
        val address = getText(element, "deliveryAddress")
        val items = parseItems(element.getElementsByTagName("items").item(0) as Element)

        return Order(id, customer, orderDate, items, status, address)
    }

    private fun parseCustomer(element: Element): Customer {
        return Customer(
            id = getText(element, "id").toInt(),
            firstName = getText(element, "firstName"),
            lastName = getText(element, "lastName"),
            email = getText(element, "email"),
            loyaltyLevel = LoyaltyLevel.valueOf(getText(element, "loyaltyLevel"))
        )
    }

    private fun parseProduct(element: Element): Product {
        val weightText = getText(element, "weight")
        return Product(
            id = getText(element, "id").toInt(),
            name = getText(element, "name"),
            category = getText(element, "category"),
            price = getText(element, "price").toDouble(),
            weight = if (weightText.isNotEmpty()) weightText.toInt() else null,
            inStock = getText(element, "inStock").toInt()
        )
    }

    private fun parseItems(element: Element): List<OrderItem> {
        val items = mutableListOf<OrderItem>()
        val itemNodes = element.getElementsByTagName("item")

        for (i in 0 until itemNodes.length) {
            val itemElement = itemNodes.item(i) as Element
            val product = parseProduct(itemElement.getElementsByTagName("product").item(0) as Element)
            val quantity = getText(itemElement, "quantity").toInt()
            val discount = getText(itemElement, "discount").toDouble()

            items.add(OrderItem(product, quantity, discount))
        }

        return items
    }

    private fun getText(element: Element, tagName: String): String {
        val nodes = element.getElementsByTagName(tagName)
        return if (nodes.length > 0) nodes.item(0).textContent.trim() else ""
    }
}

// ========== XML WRITER ==========
class XmlOrderWriter {
    fun writeOrders(orders: List<Order>, filePath: String, format: String = "FULL") {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()

        val root = document.createElement("orders")
        document.appendChild(root)

        orders.forEach { order ->
            root.appendChild(createOrderElement(document, order, format == "FULL"))
        }

        val transformer = TransformerFactory.newInstance().newTransformer()
        transformer.setOutputProperty(javax.xml.transform.OutputKeys.INDENT, "yes")
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
        transformer.transform(DOMSource(document), StreamResult(File(filePath)))
    }

    private fun createOrderElement(doc: Document, order: Order, full: Boolean): Element {
        val orderElement = doc.createElement("order")
        orderElement.setAttribute("id", order.id.toString())

        if (full) {
            // Полная информация
            val customer = doc.createElement("customer")
            customer.setAttribute("id", order.customer.id.toString())
            customer.appendChild(createElement(doc, "firstName", order.customer.firstName))
            customer.appendChild(createElement(doc, "lastName", order.customer.lastName))
            customer.appendChild(createElement(doc, "email", order.customer.email))
            customer.appendChild(createElement(doc, "loyaltyLevel", order.customer.loyaltyLevel.toString()))
            orderElement.appendChild(customer)

            orderElement.appendChild(createElement(doc, "orderDate", order.orderDate.toString()))
            orderElement.appendChild(createElement(doc, "status", order.status.toString()))
            orderElement.appendChild(createElement(doc, "deliveryAddress", order.deliveryAddress))

            val items = doc.createElement("items")
            order.items.forEach { item ->
                val itemElement = doc.createElement("item")

                val product = doc.createElement("product")
                product.setAttribute("id", item.product.id.toString())
                product.appendChild(createElement(doc, "name", item.product.name))
                product.appendChild(createElement(doc, "category", item.product.category))
                product.appendChild(createElement(doc, "price", "%.2f".format(item.product.price)))
                item.product.weight?.let { product.appendChild(createElement(doc, "weight", it.toString())) }
                product.appendChild(createElement(doc, "inStock", item.product.inStock.toString()))

                itemElement.appendChild(product)
                itemElement.appendChild(createElement(doc, "quantity", item.quantity.toString()))
                itemElement.appendChild(createElement(doc, "discount", "%.2f".format(item.discount)))

                items.appendChild(itemElement)
            }
            orderElement.appendChild(items)
            orderElement.appendChild(createElement(doc, "totalAmount", "%.2f".format(order.getTotalAmount())))
        } else {
            // Упрощенная информация
            orderElement.appendChild(createElement(doc, "orderDate", order.orderDate.toString()))
            orderElement.appendChild(createElement(doc, "status", order.status.toString()))
            orderElement.appendChild(createElement(doc, "customerName", "${order.customer.firstName} ${order.customer.lastName}"))
            orderElement.appendChild(createElement(doc, "totalAmount", "%.2f".format(order.getTotalAmount())))
        }

        return orderElement
    }

    private fun createElement(doc: Document, name: String, value: String): Element {
        val element = doc.createElement(name)
        element.appendChild(doc.createTextNode(value))
        return element
    }
}

// ========== ORDER PROCESSOR ==========
class OrderProcessor {
    private val orders = mutableListOf<Order>()
    private val products = mutableSetOf<Product>()
    private val customers = mutableSetOf<Customer>()

    fun addOrders(newOrders: List<Order>) {
        orders.addAll(newOrders)
        newOrders.forEach { order ->
            customers.add(order.customer)
            order.items.forEach { products.add(it.product) }
        }
    }

    // Основные методы
    fun getOrdersByStatus(status: OrderStatus): List<Order> =
        orders.filter { it.status == status }

    fun getOrdersByMonth(month: Int, year: Int): List<Order> =
        orders.filter { it.orderDate.monthValue == month && it.orderDate.year == year }

    fun getOrdersByCustomer(customerId: Int): List<Order> =
        orders.filter { it.customer.id == customerId }

    fun getTopExpensiveOrders(limit: Int): List<Order> =
        orders.sortedByDescending { it.getTotalAmount() }.take(limit)

    fun getOrdersByCategory(category: String): List<Order> =
        orders.filter { it.containsCategory(category) }

    fun getCustomersByLevel(level: LoyaltyLevel): List<Customer> =
        customers.filter { it.loyaltyLevel == level }

    fun getAllOrders(): List<Order> = orders.toList()
    fun getAllProducts(): List<Product> = products.toList()
    fun getAllCustomers(): List<Customer> = customers.toList()

    // Статистика
    fun getStatistics(): OrderStatistics {
        if (orders.isEmpty()) return OrderStatistics(0, 0.0, 0.0, emptyMap(), null, emptyMap())

        val totalRevenue = orders.sumOf { it.getTotalAmount() }
        val avgOrder = totalRevenue / orders.size

        val byStatus = orders.groupingBy { it.status }.eachCount()

        val popularProduct = findPopularProduct()

        val revenueByMonth = orders.groupBy {
            "${it.orderDate.monthValue}/${it.orderDate.year}"
        }.mapValues { (_, ords) -> ords.sumOf { it.getTotalAmount() } }

        return OrderStatistics(
            orders.size, totalRevenue, avgOrder, byStatus, popularProduct, revenueByMonth
        )
    }

    private fun findPopularProduct(): Product? {
        val counts = mutableMapOf<Product, Int>()
        orders.forEach { order ->
            order.items.forEach { item ->
                counts[item.product] = counts.getOrDefault(item.product, 0) + item.quantity
            }
        }
        return counts.maxByOrNull { it.value }?.key
    }
}

// ========== MAIN APPLICATION ==========
fun main() {
    val scanner = Scanner(System.`in`)
    val processor = OrderProcessor()

    println("=== СИСТЕМА УЧЕТА ЗАКАЗОВ ИНТЕРНЕТ-МАГАЗИНА ===")

    try {
        // Загрузка данных
        println("Загрузка заказов из orders.xml...")
        val reader = XmlOrderReader()
        val orders = reader.readOrders("orders.xml")
        processor.addOrders(orders)
        println("Загружено ${orders.size} заказов")

    } catch (e: Exception) {
        println("Ошибка загрузки: ${e.message}")
        println("Создание тестовых данных...")
        processor.addOrders(createSampleOrders())
    }

    while (true) {
        printMenu()
        print("Выберите действие: ")

        when (scanner.nextInt()) {
            1 -> showAllOrders(processor)
            2 -> filterByStatus(processor, scanner)
            3 -> filterByCustomer(processor, scanner)
            4 -> filterByMonth(processor, scanner)
            5 -> showTopOrders(processor, scanner)
            6 -> filterByCategory(processor, scanner)
            7 -> showStatistics(processor)
            8 -> saveFilteredOrders(processor, scanner)
            9 -> saveCustomerReport(processor, scanner)
            0 -> {
                println("Выход из программы.")
                return
            }
            else -> println("Неверный выбор. Попробуйте снова.")
        }

        scanner.nextLine() // Очистка буфера
        println("\nНажмите Enter для продолжения...")
        scanner.nextLine()
    }
}

fun printMenu() {
    println("\n=== МЕНЮ ===")
    println("1. Показать все заказы")
    println("2. Найти заказы по статусу")
    println("3. Найти заказы покупателя")
    println("4. Заказы за определенный месяц")
    println("5. Топ самых дорогих заказов")
    println("6. Заказы с товарами категории")
    println("7. Показать статистику")
    println("8. Сохранить отфильтрованные заказы в XML")
    println("9. Сохранить отчет по покупателю")
    println("0. Выход")
}

// Функции для меню
fun showAllOrders(processor: OrderProcessor) {
    println("\n=== ВСЕ ЗАКАЗЫ (${processor.getAllOrders().size}) ===")
    processor.getAllOrders().forEach { order ->
        println("Заказ #${order.id} от ${order.orderDate}: ${order.status}")
        println("  Покупатель: ${order.customer.firstName} ${order.customer.lastName}")
        println("  Сумма: ${"%.2f".format(order.getTotalAmount())} руб.")
        println("  Товаров: ${order.items.size}")
        println()
    }
}

fun filterByStatus(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ФИЛЬТРАЦИЯ ПО СТАТУСУ ===")
    OrderStatus.values().forEachIndexed { i, status -> println("${i + 1}. $status") }
    print("Выберите статус: ")
    val choice = scanner.nextInt() - 1

    if (choice in OrderStatus.values().indices) {
        val status = OrderStatus.values()[choice]
        val orders = processor.getOrdersByStatus(status)
        println("\nНайдено ${orders.size} заказов со статусом $status:")
        orders.forEach { println("  #${it.id} от ${it.orderDate} - ${it.getTotalAmount()} руб.") }

        print("\nСохранить в файл? (y/n): ")
        if (scanner.next().equals("y", ignoreCase = true)) {
            print("Имя файла (без .xml): ")
            val fileName = scanner.next()
            XmlOrderWriter().writeOrders(orders, "$fileName.xml")
            println("Сохранено в $fileName.xml")
        }
    } else {
        println("Неверный выбор")
    }
}

fun filterByCustomer(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ФИЛЬТРАЦИЯ ПО ПОКУПАТЕЛЮ ===")
    processor.getAllCustomers().forEach {
        println("ID: ${it.id} - ${it.firstName} ${it.lastName} (${it.loyaltyLevel})")
    }
    print("Введите ID покупателя: ")
    val id = scanner.nextInt()

    val orders = processor.getOrdersByCustomer(id)
    if (orders.isNotEmpty()) {
        val customer = orders.first().customer
        println("\nЗаказы покупателя ${customer.firstName} ${customer.lastName}:")
        orders.forEach {
            println("  #${it.id} от ${it.orderDate}: ${it.status} - ${"%.2f".format(it.getTotalAmount())} руб.")
        }
    } else {
        println("Заказы не найдены")
    }
}

fun filterByMonth(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ФИЛЬТРАЦИЯ ПО МЕСЯЦУ ===")
    print("Месяц (1-12): ")
    val month = scanner.nextInt()
    print("Год (2024): ")
    val year = scanner.nextInt()

    val orders = processor.getOrdersByMonth(month, year)
    println("\nЗаказов за $month/$year: ${orders.size}")
    orders.forEach {
        println("  #${it.id} - ${it.customer.firstName} ${it.customer.lastName}: ${"%.2f".format(it.getTotalAmount())} руб.")
    }
}

fun showTopOrders(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ТОП ЗАКАЗОВ ПО СУММЕ ===")
    print("Сколько заказов показать: ")
    val limit = scanner.nextInt()

    val orders = processor.getTopExpensiveOrders(limit)
    orders.forEachIndexed { index, order ->
        println("${index + 1}. Заказ #${order.id}: ${"%.2f".format(order.getTotalAmount())} руб.")
        println("   Покупатель: ${order.customer.firstName} ${order.customer.lastName}")
        println("   Дата: ${order.orderDate}, Статус: ${order.status}")
    }
}

fun filterByCategory(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ФИЛЬТРАЦИЯ ПО КАТЕГОРИИ ===")
    val categories = processor.getAllProducts().map { it.category }.distinct()
    categories.forEachIndexed { i, cat -> println("${i + 1}. $cat") }

    print("Выберите категорию: ")
    val choice = scanner.nextInt() - 1

    if (choice in categories.indices) {
        val category = categories[choice]
        val orders = processor.getOrdersByCategory(category)
        println("\nЗаказов с товарами категории '$category': ${orders.size}")
        orders.forEach { order ->
            val items = order.items.filter { it.product.category == category }
            println("  Заказ #${order.id}: ${items.size} товаров на ${"%.2f".format(items.sumOf { it.calculateItemTotal() })} руб.")
        }
    }
}

fun showStatistics(processor: OrderProcessor) {
    val stats = processor.getStatistics()
    println("\n=== СТАТИСТИКА ===")
    println("Всего заказов: ${stats.totalOrders}")
    println("Общая выручка: ${"%.2f".format(stats.totalRevenue)} руб.")
    println("Средний чек: ${"%.2f".format(stats.averageOrderValue)} руб.")

    println("\nЗаказов по статусам:")
    stats.ordersByStatus.forEach { (status, count) -> println("  $status: $count") }

    println("\nВыручка по месяцам:")
    stats.revenueByMonth.forEach { (month, revenue) -> println("  $month: ${"%.2f".format(revenue)} руб.") }

    stats.mostPopularProduct?.let {
        println("\nСамый популярный товар: ${it.name} (категория: ${it.category})")
    }
}

fun saveFilteredOrders(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== СОХРАНЕНИЕ ОТФИЛЬТРОВАННЫХ ЗАКАЗОВ ===")
    println("1. По статусу")
    println("2. По месяцу")
    println("3. По уровню лояльности")
    println("4. По категории товара")
    print("Выберите фильтр: ")

    val choice = scanner.nextInt()
    scanner.nextLine()

    val orders = when (choice) {
        1 -> {
            print("Статус (NEW, DELIVERED и т.д.): ")
            val status = OrderStatus.valueOf(scanner.nextLine().uppercase())
            processor.getOrdersByStatus(status)
        }
        2 -> {
            print("Месяц (1-12): ")
            val month = scanner.nextInt()
            print("Год: ")
            val year = scanner.nextInt()
            processor.getOrdersByMonth(month, year)
        }
        3 -> {
            print("Уровень лояльности (BRONZE, SILVER и т.д.): ")
            val level = LoyaltyLevel.valueOf(scanner.nextLine().uppercase())
            val customers = processor.getCustomersByLevel(level)
            customers.flatMap { processor.getOrdersByCustomer(it.id) }
        }
        4 -> {
            print("Категория товара: ")
            val category = scanner.nextLine()
            processor.getOrdersByCategory(category)
        }
        else -> emptyList()
    }

    if (orders.isNotEmpty()) {
        print("Имя файла (без .xml): ")
        val fileName = scanner.nextLine()
        print("Формат (FULL - полный, SIMPLIFIED - упрощенный): ")
        val format = scanner.nextLine()

        XmlOrderWriter().writeOrders(orders, "$fileName.xml", format)
        println("Сохранено ${orders.size} заказов в $fileName.xml")
    } else {
        println("Нет заказов для сохранения")
    }
}

fun saveCustomerReport(processor: OrderProcessor, scanner: Scanner) {
    println("\n=== ОТЧЕТ ПО ПОКУПАТЕЛЮ ===")
    processor.getAllCustomers().forEach {
        println("ID: ${it.id} - ${it.firstName} ${it.lastName}")
    }
    print("Введите ID покупателя: ")
    val id = scanner.nextInt()

    val orders = processor.getOrdersByCustomer(id)
    if (orders.isNotEmpty()) {
        print("Имя файла (без .xml): ")
        val fileName = scanner.next()

        // Создаем упрощенный отчет
        val writer = XmlOrderWriter()
        val docFactory = DocumentBuilderFactory.newInstance()
        val docBuilder = docFactory.newDocumentBuilder()
        val doc = docBuilder.newDocument()

        val root = doc.createElement("customerReport")
        doc.appendChild(root)

        val customer = orders.first().customer
        val custElement = doc.createElement("customer")
        custElement.setAttribute("id", customer.id.toString())
        custElement.appendChild(createElement(doc, "name", "${customer.firstName} ${customer.lastName}"))
        custElement.appendChild(createElement(doc, "email", customer.email))
        custElement.appendChild(createElement(doc, "loyaltyLevel", customer.loyaltyLevel.toString()))
        root.appendChild(custElement)

        val ordersElement = doc.createElement("orders")
        ordersElement.setAttribute("count", orders.size.toString())

        val total = orders.sumOf { it.getTotalAmount() }
        ordersElement.appendChild(createElement(doc, "totalSpent", "%.2f".format(total)))

        orders.forEach { order ->
            val orderElement = doc.createElement("order")
            orderElement.setAttribute("id", order.id.toString())
            orderElement.appendChild(createElement(doc, "date", order.orderDate.toString()))
            orderElement.appendChild(createElement(doc, "status", order.status.toString()))
            orderElement.appendChild(createElement(doc, "total", "%.2f".format(order.getTotalAmount())))
            ordersElement.appendChild(orderElement)
        }

        root.appendChild(ordersElement)

        val transformer = TransformerFactory.newInstance().newTransformer()
        transformer.setOutputProperty(javax.xml.transform.OutputKeys.INDENT, "yes")
        transformer.transform(DOMSource(doc), StreamResult(File("$fileName.xml")))

        println("Отчет сохранен в $fileName.xml")
    } else {
        println("У покупателя нет заказов")
    }
}

private fun createElement(doc: Document, name: String, value: String): Element {
    val element = doc.createElement(name)
    element.appendChild(doc.createTextNode(value))
    return element
}

// Создание тестовых данных
fun createSampleOrders(): List<Order> {
    val products = listOf(
        Product(1, "Ноутбук ASUS", "Ноутбуки", 54999.99, 1500, 25),
        Product(2, "Мышь беспроводная", "Аксессуары", 1999.99, 120, 100),
        Product(3, "iPhone 15", "Смартфоны", 89999.99, 200, 15),
        Product(4, "Клавиатура", "Периферия", 3499.99, 800, 50),
        Product(5, "Наушники", "Аксессуары", 5999.99, 300, 75)
    )

    val customers = listOf(
        Customer(1, "Иван", "Петров", "ivan@mail.com", LoyaltyLevel.GOLD),
        Customer(2, "Мария", "Сидорова", "maria@mail.com", LoyaltyLevel.SILVER),
        Customer(3, "Алексей", "Иванов", "alex@mail.com", LoyaltyLevel.BRONZE),
        Customer(4, "Елена", "Смирнова", "elena@mail.com", LoyaltyLevel.PLATINUM)
    )

    return listOf(
        Order(
            1001, customers[0], LocalDate.of(2024, 3, 15),
            listOf(OrderItem(products[0], 1, 5.0), OrderItem(products[1], 2, 0.0)),
            OrderStatus.DELIVERED, "Москва, ул. Ленина, д. 10"
        ),
        Order(
            1002, customers[1], LocalDate.of(2024, 2, 20),
            listOf(OrderItem(products[2], 1, 10.0)),
            OrderStatus.PROCESSING, "СПб, Невский пр., д. 25"
        ),
        Order(
            1003, customers[2], LocalDate.of(2024, 3, 10),
            listOf(OrderItem(products[3], 1, 0.0), OrderItem(products[4], 1, 15.0)),
            OrderStatus.SHIPPED, "Екатеринбург, ул. Мира, д. 5"
        ),
        Order(
            1004, customers[3], LocalDate.of(2024, 1, 5),
            listOf(OrderItem(products[0], 1, 0.0), OrderItem(products[2], 1, 0.0)),
            OrderStatus.DELIVERED, "Новосибирск, ул. Красная, д. 15"
        )
    )
}
