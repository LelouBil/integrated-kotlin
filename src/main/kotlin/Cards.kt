package net.leloubil

import kotlin.reflect.KProperty
import kotlin.reflect.KType
import kotlin.reflect.typeOf


abstract class VariableCard<out T : IType> {
    abstract val id: Int
    abstract val name: String?
    open val virtual
        get() = false
    protected abstract val computation: EvaluationLazy<T>

    abstract val valueDisplay: String

    context(_: EvaluationScope)
    val value: T
        get() {
            implicit().registerUsed(this)
            return computation.value
        }

    protected abstract fun renamed(newName: String): VariableCard<T>

    operator fun getValue(thisRef: Nothing?, property: KProperty<*>): VariableCard<T> {
        return renamed(property.name)
    }
}

data class ConstantCard<out T : IType>(
    override val id: Int,
    override val name: String? = null,
    private val constant: T,
    private val typeShortName: String
) : VariableCard<T>() {
    override val computation = EvaluationLazy { constant }

    override val valueDisplay: String = buildString {
        append("(id=")
        append(id)
        if(name != null) {
            append(",name=")
            append(name)
        }
        append(",type=")
        append(typeShortName)
        append(")")
    }

    override fun toString(): String = "Card(id=$id, name=$name, value=$constant)"

    override fun renamed(newName: String): ConstantCard<T> {
        return ConstantCard(
            id = id,
            name = newName,
            typeShortName = typeShortName,
            constant = constant
        )
    }
}


data class ComputationCard<out T : IType>(
    override val id: Int,
    override val name: String? = null,
    val definition: String,
    val typeName: String,
    override val virtual: kotlin.Boolean = false,
    val compute: EvaluationScope.() -> T
) : VariableCard<T>() {
    override val computation = EvaluationLazy {
        compute()
    }

    override val valueDisplay: String = definition

    override fun toString(): String = buildString {
        append("Card(id=")
        append(id)
        append(", name=")
        append(name)
        append(", value=")
        append(definition)
        append(", type=")
        append(typeName)
        if (virtual) {
            append(", virtual=true")
        }
        append(")")
    }

    override fun renamed(newName: String): ComputationCard<T> {
        return ComputationCard(
            id = id,
            name = newName,
            definition = definition,
            typeName = typeName,
            compute = compute
        )
    }

}

