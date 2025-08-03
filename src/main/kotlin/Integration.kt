package net.leloubil

interface IntegrationScope{
    fun newID(): Int
    fun <T> cache(key: Any, function: IntegrationScope.() -> T): T
}

inline fun integrate(block: IntegrationScope.() -> Unit): Unit {
    val cache = mutableMapOf<Any, Any>()
    val scope = object : IntegrationScope {
        private var idCounter = 0

        override fun newID(): Int {
            return idCounter++
        }

        override fun <T> cache(key: Any, function: IntegrationScope.() -> T): T {
            @Suppress("UNCHECKED_CAST")
            return cache.getOrPut(key) {
                function(this) as Any
            } as T
        }
    }
    scope.block()
}




interface EvaluationScope: IntegrationScope{
    fun registerUsed(card: VariableCard<*>)
}


fun <T : IType> IntegrationScope.materialize(card: VariableCard<T>): T {
    val used = mutableSetOf<VariableCard<*>>()
    val evaluationScope = object : EvaluationScope, IntegrationScope by this {
        override fun registerUsed(card: VariableCard<*>) {
            used.add(card)
        }
    }

    val res = with(evaluationScope) {
        card.value
    }
    println("Materializing card $card")
    println("Used cards: ")
    used.remove(card)
    used.filter { !it.virtual }.forEach { println(" - $it") }
    println("Result: $res")
    return res
}


data class EvaluationLazy<out T>(private val compute: EvaluationScope.() -> T) {
    private var lazyValue: T? = null
    private var isComputed = false

    context(_: EvaluationScope)
    val value: T
        get() {
            if (!isComputed) {
                lazyValue = compute(implicit())
                isComputed = true
            }
            return lazyValue ?: error("Unreachable")
        }

}

