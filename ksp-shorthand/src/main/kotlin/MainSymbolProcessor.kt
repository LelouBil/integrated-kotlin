package net.leloubil
import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.getKotlinClassByName
import com.google.devtools.ksp.outerType
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.KSTypeReference
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.ksp.TypeParameterResolver
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import com.squareup.kotlinpoet.ksp.toTypeParameterResolver

class MainSymbolProcessor(
    private val generator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {
    @OptIn(KspExperimental::class)
    override fun process(resolver: Resolver): List<KSAnnotated> {
        val functions = mutableListOf<FunSpec>()
        val symbolsWithAnnotation = resolver.getSymbolsWithAnnotation("net.leloubil.Builtin")
        val ksType = resolver.getKotlinClassByName("net.leloubil.Operator")
            ?: throw IllegalArgumentException("Could not find Operator class")
        symbolsWithAnnotation.forEach { fn ->
            if (fn !is KSFunctionDeclaration){
                throw IllegalArgumentException("Expected a function declaration, but found: ${fn::class.simpleName}")
            }
            val annotation = fn.annotations.firstOrNull { it.annotationType.resolve().declaration.qualifiedName?.asString() == "net.leloubil.Builtin" }
            val maxDepth = annotation!!.arguments.firstOrNull { it.name?.asString() == "maxDepth" }?.value as? Int
            functions.add(generateShortHand(fn,maxDepth?.takeUnless { it < 0 }))
        }
        if (functions.isNotEmpty()) {
            logger.info("Generated ${functions.size} shorthand functions")
            // Here you would write the generated functions to a file
            // For now, we just log the function names
            functions.forEach { logger.info("Generated function: ${it.name}") }

            val f = FileSpec.builder("net.leloubil","shorthandFunctions")
                .addFunctions(functions)
                .build()
            generator.createNewFile(
                Dependencies(false),
                "net.leloubil",
                "shorthandFunctions",
            ).bufferedWriter().use {
                f.writeTo(it)
            }

        } else {
            logger.info("No functions with @Builtin annotation found")
        }
        return emptyList()
    }

    private fun generateShortHand(fn: KSFunctionDeclaration, depth: Int? = null): FunSpec {
        val IntTypeName = ClassName.bestGuess("net.leloubil.IntegrationScope")
        val variableCardType = ClassName.bestGuess("net.leloubil.VariableCard")
        logger.info("Generating shorthand for function: ${fn.simpleName.asString()}")
        // Here you would implement the logic to generate the shorthand function
        // For now, we just return a placeholder function
        val typeVariables: List<TypeVariableName> = fn.typeParameters.map {
            val typeVariableName = TypeVariableName(
                name = it.name.asString(),
                it.bounds.map { b ->
                    b.toTypeName()
                }.toList(),

                )
            typeVariableName.copy(
                reified = true
            )
        }
        val retType = fn.returnType!!.resolve()
        val className = retType.declaration.qualifiedName!!.asString()
        if (!className.matches(Regex("net.leloubil.Operator(\\d*)"))) {
            throw IllegalArgumentException("Return type must be Operator, but found: $className")
        }

        val typeParamResolver = fn.typeParameters.toTypeParameterResolver()
        val parameters = mutableListOf<ParameterSpec>()
        var index = 0
        var current: KSType? = retType
        var returnType: KSType? = null

        while (current != null && (depth == null || index < depth)) {
            val paramCount = current.arguments.size - 1
            for (i in 0 until paramCount) {
                val paramType = current.arguments[i].type!!
                parameters.add(
                    ParameterSpec.builder(
                        name = "arg$index",
                        type = variableCardType.parameterizedBy(paramType.toTypeName(typeParamResolver))
                    ).build()
                )
                index++
            }
            val second = current.arguments[paramCount]
            val asString = second.type!!.resolve().declaration.qualifiedName!!.asString()
            if(
                asString.matches(Regex("net.leloubil.Operator(\\d*)"))
                && (depth == null || index < depth)
                ) {
                // We have a nested operator, we need to go deeper
                current = second.type!!.resolve()
            } else {
                // We reached the end of the chain
                current = null
                returnType = second.type!!.resolve()
            }
        }

        val typeParams = fn.typeParameters.map { it.name.asString() }
        val typeParamString = if(typeParams.isNotEmpty()) {
            "<${typeParams.joinToString(", ")}>"
        } else {
            ""
        }
        val factoryCall = "${fn.simpleName.asString()}$typeParamString()"
        logger.info("Factory call: $factoryCall")
        val args = parameters.joinToString(", ") { it.name }
        logger.info("Arguments: $args")
        val finalCall = "$factoryCall($args)"

        val returnType1 = returnType!!.toTypeName(typeParamResolver)
        val finalRet = variableCardType.parameterizedBy(returnType1)
        return FunSpec.builder(fn.simpleName.asString())
            .receiver(IntTypeName)
            .addTypeVariables(typeVariables)
            .addParameters(parameters)
            .returns(finalRet)
            .addStatement("return $finalCall")
            .addModifiers(KModifier.INLINE)
            .build()
    }

    class Provider: SymbolProcessorProvider {
        override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
            return MainSymbolProcessor(
                environment.codeGenerator,
                environment.logger
            )
        }

    }
}
