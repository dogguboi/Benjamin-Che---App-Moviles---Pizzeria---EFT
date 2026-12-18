package com.pizzeria.datos.modelo

/** Tipos de pizza de la carta, con su precio base (tamaño mediano) e ingredientes incluidos. */
enum class TipoPizza(val etiqueta: String, val precioBase: Int, val ingredientes: List<String>) {
    MARGARITA("Margarita", 7990, listOf("mozzarella", "tomate", "albahaca")),
    PEPPERONI("Pepperoni", 8990, listOf("mozzarella", "pepperoni")),
    CUATRO_QUESOS("Cuatro Quesos", 9990, listOf("mozzarella", "gorgonzola", "parmesano", "provolone")),
    HAWAIANA("Hawaiana", 8990, listOf("mozzarella", "jamón", "piña")),
    VEGETARIANA("Vegetariana", 8490, listOf("mozzarella", "champiñones", "pimentón", "aceitunas", "cebolla")),
    NAPOLITANA("Napolitana", 8490, listOf("mozzarella", "tomate", "orégano", "aceitunas"));
}

/** Tamaño de la pizza: el precio base se multiplica por [factor]. */
enum class Tamano(val etiqueta: String, val diametro: String, val factor: Double) {
    PERSONAL("Personal", "20 cm", 0.6),
    MEDIANA("Mediana", "30 cm", 1.0),
    FAMILIAR("Familiar", "40 cm", 1.5);
}

/** Cómo recibe el cliente su pedido. */
enum class PreferenciaEntrega(val etiqueta: String, val costo: Int) {
    DOMICILIO("Despacho a domicilio", 1500),
    RETIRO("Retiro en el local", 0);
}

/** Ingredientes que se pueden agregar a cualquier pizza (cada uno suma [Precios.PRECIO_INGREDIENTE_EXTRA]). */
object IngredientesExtra {
    val disponibles: List<String> = listOf(
        "Queso extra", "Champiñones", "Aceitunas", "Jamón", "Pimentón", "Cebolla", "Tocino", "Choclo"
    )
}

/** Busca un valor de enum por su nombre; si no existe devuelve [porDefecto] (datos antiguos o corruptos). */
inline fun <reified T : Enum<T>> enumSeguro(nombre: String?, porDefecto: T): T =
    enumValues<T>().firstOrNull { it.name == nombre } ?: porDefecto
