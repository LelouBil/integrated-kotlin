package net.leloubil

import kotlin.reflect.typeOf

interface IType

data class Integer(val value: Int) : IType

data class Operator<A : IType, B : IType>(
    val function: (EvaluationScope, VariableCard<A>) -> B,
    val aName: String,
    val bName: String,
    val name: String?
) : IType {
    override fun toString(): String = buildString {
        append("Operator")
        append(" ")
        if (name != null) {
            append("'$name'")
            append(" ")
        }
        append("($aName -> $bName)")
    }

    context(i: IntegrationScope)
    operator fun invoke(a: VariableCard<A>): ComputationCard<B> =
        ComputationCard(
            id = i.newID(),
            virtual = true,
            name = name,
            definition = "($name (${a.valueDisplay}))",
            typeName = bName,
            compute = { function(implicit(), a) }
        )
}

data class List<T : IType>(
    val elements: kotlin.collections.List<T>
) : IType {
    constructor(vararg elements: T) : this(elements.toList())
}

data class Boolean(val value: kotlin.Boolean) : IType

context(i: IntegrationScope)
inline operator fun <A : IType, B : IType, reified C : IType> Operator2<A, B, C>.invoke(
    a: VariableCard<A>,
    b: VariableCard<B>,
): ComputationCard<C> {
    return ComputationCard(
        id = i.newID(),
        name = "$name ${a.name} ${b.name}",
        definition = "($name ${a.valueDisplay} ${b.valueDisplay})",
        virtual = true,
        typeName = shortName<C>(),
        compute = {
            this@invoke(a).value(b).value
        }
    )
}


context(i: IntegrationScope)
inline operator fun <A : IType, B : IType, reified C : IType,reified D: IType> Operator3<A, B, C,D>.invoke(
    a: VariableCard<A>,
    b: VariableCard<B>,
    c: VariableCard<C>
): ComputationCard<D> {
    return ComputationCard(
        id = i.newID(),
        name = "$name ${a.name} ${b.name} ${c.name}",
        definition = "($name ${a.valueDisplay} ${b.valueDisplay} ${c.valueDisplay})",
        virtual = true,
        typeName = shortName<D>(),
        compute = {
            this@invoke(a).value(b).value(c).value
        }
    )
}


@PublishedApi
internal fun shortNameOfTyp(type: kotlin.reflect.KType): String {
    return when (type.classifier) {
        Operator::class -> "(" + type.arguments.joinToString(" -> ") { shortNameOfTyp(it.type!!) } + ")"
        List::class -> "List<${shortNameOfTyp(type.arguments.first().type!!)}>"
        else if type.arguments.isEmpty() -> type.toString().substringAfterLast('.')
        else -> error("Unexpected type for shortName: $type")
    }
}

inline fun <reified T : IType> shortName(): String {
    val tType = typeOf<T>()
    return shortNameOfTyp(tType)
}


inline fun <reified A : IType, reified B : IType> operator(
    name: String,
    noinline function: EvaluationScope.(VariableCard<A>) -> B
): Operator<A, B> = Operator(
    function,
    shortName<A>(),
    shortName<B>(),
    name
)

typealias Operator2<A, B, C> = Operator<A, Operator<B, C>>
typealias Operator3<A, B, C, D> = Operator<A, Operator2<B, C, D>>
typealias Operator4<A, B, C, D, E> = Operator<A, Operator3<B, C, D, E>>

inline fun <reified A : IType, reified B : IType, reified C : IType> operator2(
    name: String,
    noinline function: EvaluationScope.(VariableCard<A>, VariableCard<B>) -> C
): Operator2<A, B, C> = Operator2(
    { _, a ->
        Operator(
            { scope, b -> scope.function(a, b) },
            shortName<B>(),
            shortName<C>(),
            null
        )
    },
    shortName<A>(),
    shortName<Operator<B, C>>(),
    name
)

inline fun <reified A : IType, reified B : IType, reified C : IType, reified D : IType> operator3(
    name: String,
    noinline function: EvaluationScope.(VariableCard<A>, VariableCard<B>, VariableCard<C>) -> D
): Operator3<A, B, C, D> = Operator3(
    { _, a ->
        Operator2(
            { _, b ->
                Operator(
                    { scope, c -> scope.function(a, b, c) },
                    shortName<C>(),
                    shortName<D>(),
                    null
                )
            },
            shortName<B>(),
            shortName<C>(),
            null
        )
    },
    shortName<A>(),
    shortName<Operator2<B, C, D>>(),
    name
)




