package net.leloubil


@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class Builtin(
    val maxDepth: Int = -1
)

@Builtin
inline fun <reified A : IType, reified B : IType> apply() =
    operator2<Operator<A, B>, A, B>("apply") { op, firstArg ->
        op.value.function(implicit(), firstArg)
    }

@Builtin
inline fun <reified A : IType, reified B : IType,reified C: IType> apply2(): Operator3<Operator2<A, B, C>, A, B, C> =
    operator3<Operator2<A, B,C>, A, B,C>("apply") { op, firstArg, secondArg ->
        op.value.function(implicit(), firstArg)(secondArg).value
    }


@Builtin
inline fun <reified T : IType> get() =
    operator2<List<T>, Integer, T>("get") { list, index ->
        list.value.elements.getOrElse(index.value.value) {
            throw IndexOutOfBoundsException("Index ${index.value.value} out of bounds for list of size ${list.value.elements.size}")
        }
    }


@Builtin(maxDepth = 1)
inline fun <reified A : IType, reified B : IType, reified C : IType>
        flip(): Operator<Operator2<A, B, C>, Operator2<B, A, C>> =
    operator("flip") { op ->
        operator2("flipped_${op.name}") { b, a ->
            op.value.function(implicit(), a).function(implicit(), b)
        }
    }


@Builtin(maxDepth = 2)
inline fun <reified A : IType, reified B : IType, reified C : IType>
        pipe(): Operator2<Operator<A, B>, Operator<B, C>, Operator<A, C>> =
    operator2("pipe") { op1, op2 ->
        operator("${op1.name}_piped_${op2.name}") { a: VariableCard<A> ->
            val op1: Operator<A, B> = op1.value
            val op2: Operator<B, C> = op2.value
            val resA: ComputationCard<B> = op1(a)
            val resB: ComputationCard<C> = op2(resA)
            resB.value
        }
    }

@Builtin
inline fun <reified T : IType>
        equals(): Operator2<T, T, Boolean> =
    operator2("equals") { a, b ->
        Boolean(a.value == b.value)
    }



val addition = operator2<Integer, Integer, Integer>("addition") { a, b ->
    Integer(a.value.value + b.value.value)
}

context(integrationScope: IntegrationScope)
inline fun <reified T : IType> T.card(): ConstantCard<T> = ConstantCard(
    integrationScope.newID(),
    typeShortName = shortName<T>(),
    constant = this
)

