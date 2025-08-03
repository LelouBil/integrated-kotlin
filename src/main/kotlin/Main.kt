package net.leloubil


inline fun <reified T : IType> IntegrationScope.elementXEquals():
        VariableCard<Operator3<List<T>, Integer, T, Boolean>> {
    val pipe: Operator2<
            Operator<Integer, T>,
            Operator2<T, T, Boolean>,
            Operator2<Integer, T, Boolean>
            > = pipe()
    val specPipe: VariableCard<
            Operator2<
                    Operator<Integer, T>,
                    Operator2<T, T, Boolean>,
                    Operator2<Integer, T, Boolean>
                    >
            > = pipe.card()

    val autre:
            VariableCard<
                    Operator4<
                            List<T>, Operator2<T, T, Boolean>, Integer, T,
                            Boolean
                            >
                    > = pipe(
        get<T>().card(),
        specPipe
    )


    val left: VariableCard<
            Operator4<
                    Operator2<T, T, Boolean>, List<T>, Integer, T,
                    Boolean
                    >
            > = flip(
        autre
    )

    return apply<_, _>(
            left,
            equals<T>().card()
        )
}


fun main() = integrate {


    val resultCard = apply2(
        elementXEquals<Integer>(),
        List(Integer(3), Integer(4)).card(),
        Integer(0).card<Integer>()
    )

    val result = materialize(apply(resultCard, Integer(3).card()))

}

