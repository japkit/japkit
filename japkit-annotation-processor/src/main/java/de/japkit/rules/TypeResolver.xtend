package de.japkit.rules

import de.japkit.el.ELSupport
import de.japkit.model.GenArrayType
import de.japkit.model.GenDeclaredType
import de.japkit.model.GenPrimitiveType
import de.japkit.model.GenTypeMirror
import de.japkit.model.GenUnresolvedType
import de.japkit.model.GenWildcardType
import de.japkit.services.ElementsExtensions
import de.japkit.services.ExtensionRegistry
import de.japkit.services.GenerateClassContext
import de.japkit.services.MessageCollector
import de.japkit.services.TypeElementNotFoundException
import de.japkit.services.TypesExtensions
import de.japkit.services.TypesRegistry
import java.lang.annotation.ElementType
import java.lang.annotation.Target
import java.util.List
import java.util.Set
import javax.lang.model.element.AnnotationMirror
import javax.lang.model.element.Element
import javax.lang.model.element.TypeElement
import javax.lang.model.element.TypeParameterElement
import javax.lang.model.type.ArrayType
import javax.lang.model.type.DeclaredType
import javax.lang.model.type.ErrorType
import javax.lang.model.type.PrimitiveType
import javax.lang.model.type.TypeKind
import javax.lang.model.type.TypeMirror
import javax.lang.model.type.TypeVariable
import javax.lang.model.type.WildcardType
import javax.lang.model.util.SimpleTypeVisitor8

/**Resolves type references / class selectors from templates and annotations.*/
class TypeResolver {
	val transient extension ElementsExtensions = ExtensionRegistry.get(ElementsExtensions)
	val transient extension TypesExtensions = ExtensionRegistry.get(TypesExtensions)
	val transient extension TypesRegistry = ExtensionRegistry.get(TypesRegistry)
	val transient extension GenerateClassContext = ExtensionRegistry.get(GenerateClassContext)
	val transient extension RuleFactory = ExtensionRegistry.get(RuleFactory)
	val transient extension MessageCollector = ExtensionRegistry.get(MessageCollector)
	val transient extension ELSupport = ExtensionRegistry.get(ELSupport)

	def TypeMirror resolveTypeFromAnnotationValues(
		AnnotationMirror metaAnnotation,
		String typeAvName,
		String typeArgsAvName
	) {
		createTypeIfNecessary(
			resolveTypeFromAnnotationValues(metaAnnotation, typeAvName),
			resolveTypesFromAnnotationValues(metaAnnotation, typeArgsAvName)
		)
	}

	def private TypeMirror createTypeIfNecessary(TypeMirror type, List<? extends TypeMirror> typeArgs) {
		if (type === null || typeArgs.nullOrEmpty || !(type.isDeclared || type.isError)) {
			type
		} else {
			getDeclaredType(type.asElement, typeArgs)
		}
	}

	def TypeMirror resolveTypeFromAnnotationValues(AnnotationMirror metaAnnotation, String typeAvName) {

		val selector = metaAnnotation.value(typeAvName, TypeMirror)
		selector.resolveType

	}

	def List<? extends TypeMirror> resolveTypesFromAnnotationValues(AnnotationMirror metaAnnotation,
		String typeArgsAvName) {

		val selectors = metaAnnotation.value(typeArgsAvName, typeof(TypeMirror[]))
		selectors.map(s|s.resolveType)

	}

	def TypeMirror resolveType(TypeMirror selector) {
		resolveType(selector, true)
	}

	/*
	 * Type-use annotations
	 * 
	 * The emitter only renders the type-use annotations of Gen* types (see JavaEmitter). Compiler types (javac / ECJ)
	 * carry the annotations from the source code they come from; those are never rendered. Thus, a type-use annotation
	 * is generated if and only if it has been put into a Gen* type. This happens only here and follows these rules:
	 * 
	 * 1. Annotations written on the type of a template element are taken over (resolveTemplateType). They are treated
	 *    like the annotations of template elements (see RuleUtils.templateTypeAnnotations). This includes the types of
	 *    the cases of a type switch.
	 * 2. If the template element is generated itself (field, method, parameter), its annotations are not taken over into
	 *    its type, although the compiler reports them for the leftmost type position, too (see resolveTemplateType).
	 * 3. Annotations of all other compiler types are never taken over (resolveType). This covers types from the source,
	 *    results of type functions, types of copied members and annotation values.
	 * 4. Annotations that have been taken over into a Gen* type are kept, also if the type is rebuilt. For example, a
	 *    type function returning the type of a generated element keeps its annotations.
	 * 5. Getters and setters generated for a field (@Getter, @Setter) only get the annotations of the field type that
	 *    are not applicable to declarations (see accessorType).
	 */

	/**
	 * Resolves a type that is not the type of a template element, for example a type from the source, the type of a
	 * copied member, or a type from an annotation value. Type-use annotations of compiler types are not taken over,
	 * type-use annotations of Gen* types are kept (rules 3 and 4).
	 */
	def TypeMirror resolveType(TypeMirror type, boolean required) {
		resolveType(type, required, false, emptySet)
	}

	/**
	 * Resolves the type of a template element, for example the type of a template field, the return type of a template
	 * method, the type of a template parameter, or the superclass and the interfaces of a template class. The type-use
	 * annotations written on that type are taken over (rule 1).
	 * <p>
	 * An annotation in declaration position whose target includes both declaration contexts and TYPE_USE (for example,
	 * Bean Validation's NotNull) applies to the declaration and to the type (JLS 9.7.4). Thus, the compiler reports it
	 * as annotation of the template element and as annotation of the leftmost type position. It is taken over as
	 * annotation of the generated element (see RuleUtils.createAnnotationMappingRules), but not into the type (rule 2).
	 * Otherwise, it would also show up in the types of getters and setters generated for a field. Annotations that are
	 * only applicable to types (for example, JSpecify's Nullable) are not reported as annotations of the element and
	 * are therefore taken over into the type.
	 * 
	 * @param declaringTemplateElement the template element whose type is resolved, if it is generated itself (field,
	 * method, parameter). Null otherwise (superclass, interfaces, cases of a type switch): then, the annotations of the
	 * element do not apply to anything generated except the type.
	 */
	def TypeMirror resolveTemplateType(TypeMirror type, Element declaringTemplateElement) {
		val declarationAnnotations = (declaringTemplateElement?.annotationMirrors ?: emptyList)
			.map[annotationType.qualifiedName.toString].toSet
		resolveType(type, true, true, declarationAnnotations)
	}

	/**
	 * @param fromTemplate whether the type is written in a template. If so, the type-use annotations of compiler types
	 * are taken over.
	 * @param declarationAnnotations the annotation types not to take over at the leftmost type position (rule 2)
	 */
	def private TypeMirror resolveType(TypeMirror type, boolean required, boolean fromTemplate,
		Set<String> declarationAnnotations) {
		return type.accept(new SimpleTypeVisitor8<TypeMirror, Boolean>() {
			override defaultAction(TypeMirror type, Boolean required) {
				type
			}

			override TypeMirror visitPrimitive(PrimitiveType type, Boolean required) {
				if (type instanceof GenTypeMirror) {
					type
				} else {
					type.addTypeAnnotations(type.typeAnnotations(fromTemplate, declarationAnnotations))
				}
			}

			override TypeMirror visitArray(ArrayType type, Boolean required) {
				// The leftmost type position of an array type is its innermost element type (JLS 9.7.4).
				new GenArrayType(type.componentType.resolveType(required, fromTemplate, declarationAnnotations)) => [
					annotationMirrors = type.typeAnnotations(fromTemplate, emptySet)
				]
			}

			override TypeMirror visitDeclared(DeclaredType typeOrTypeFunction, Boolean required) {
				val typeFunctionResult = resolveTypeFunctionIfNecessary(typeOrTypeFunction)

				if (typeFunctionResult === typeOrTypeFunction) {
					typeOrTypeFunction.resolveType_(required, fromTemplate, declarationAnnotations)
				} else {
					// The result of a type function is not written in the template. Thus, the type-use annotations of
					// compiler types are not taken over (rule 3). Only the annotations written on the type function
					// reference in the template are added.
					val resolvedResult = if (typeFunctionResult.isDeclared || typeFunctionResult.isError)
							(typeFunctionResult as DeclaredType).resolveType_(required, false, emptySet)
						else
							typeFunctionResult?.resolveType(required, false, emptySet)
					resolvedResult.addTypeAnnotations(
						typeOrTypeFunction.typeAnnotations(fromTemplate, declarationAnnotations))
				}
			}

			override visitError(ErrorType t, Boolean p) {
				visitDeclared(t,p)
			}

			override TypeMirror visitWildcard(WildcardType type, Boolean required) {
				if (!(type instanceof GenTypeMirror) && fromTemplate && type.containsTypeUseAnnotations) {
					new GenWildcardType(type.extendsBound?.resolveType(required, true, emptySet),
						type.superBound?.resolveType(required, true, emptySet)) => [
						annotationMirrors = type.typeAnnotations(true, emptySet)
					]
				} else {
					type
				}
			}

			// TypeVars can be used to pass parameters to type functions. Resolve them from value stack if possible.	
			override TypeMirror visitTypeVariable(TypeVariable typeVariable, Boolean required) {

				val param = typeVariable.asElement as TypeParameterElement
				
				if(param.enclosingElement instanceof TypeElement) {
					valueStack.get('''«(param.enclosingElement as TypeElement).qualifiedName».«param.simpleName»'''.
						toString) as TypeMirror ?: typeVariable
					
				} else typeVariable
			}
		}, required);

	}

	def private TypeMirror resolveType_(DeclaredType declaredType, boolean required, boolean fromTemplate,
		Set<String> declarationAnnotations) {

		try {
			var type = declaredType

			// Always try to resolve error type if the type is required
			type = if(type instanceof ErrorType && required) type.asTypeElement.asType as DeclaredType else type

			// TODO: Wird das hier wirklich noch benötigt oder ist das redundant zu anderen Mechanismen (tenfe)?
			if (type !== null && required) {
				currentAnnotatedClass.registerTypeDependencyForAnnotatedClass(type)
			}

			if (type === null) {
				type
			} else {
				// If there are type arguments, map them as well. 
				val typeArgs = declaredType.typeArguments

				val resolvedType = if (typeArgs.nullOrEmpty) {
						type
					} else {
						getDeclaredType(type.asElement as TypeElement,
							typeArgs.map[resolveType(required, fromTemplate, emptySet)])
					}
				if (resolvedType === declaredType && declaredType instanceof GenTypeMirror) {
					// Not rebuilt. Its annotations are kept as they are.
					resolvedType
				} else {
					// Newly created or rebuilt (rule 4)
					resolvedType.addTypeAnnotations(declaredType.typeAnnotations(fromTemplate, declarationAnnotations))
				}
			}
		} catch (TypeElementNotFoundException tenfe) {
			throw tenfe
		} catch (Exception e) {
			reportRuleError(e)
			throw e;
		}

	}

	/**
	 * The type-use annotations of the given (unresolved) type that shall be put into the Gen* type that results from
	 * resolving it.
	 */
	private def List<? extends AnnotationMirror> typeAnnotations(TypeMirror type, boolean fromTemplate,
		Set<String> declarationAnnotations) {
		if (type instanceof GenTypeMirror) {
			// Already taken over before (rule 4). Keep them as they are, without evaluating them again.
			type.annotationMirrors
		} else if (fromTemplate) {
			// Rules 1 and 2. RuleUtils is not a field, since it depends on TypeResolver itself.
			ExtensionRegistry.get(RuleUtils).templateTypeAnnotations(
				type.annotationMirrors.filter[!declarationAnnotations.contains(annotationType.qualifiedName.toString)].
					toList)
		} else {
			// Rule 3
			emptyList
		}
	}

	/**
	 * Returns the type with the given type-use annotations added. Since only Gen* types carry type-use annotations that
	 * are rendered, a Gen* copy is created. Returns the type unchanged if there are no annotations to add or if the type
	 * cannot carry type-use annotations.
	 */
	private def TypeMirror addTypeAnnotations(TypeMirror type, List<? extends AnnotationMirror> annotations) {
		if (type === null || annotations.empty) {
			return type
		}
		val GenTypeMirror annotatedType = switch type {
			GenUnresolvedType:
				new GenUnresolvedType(type.qualifiedName, type.innerClass, type.typeArguments)
			DeclaredType case type.kind == TypeKind.DECLARED:
				new GenDeclaredType(type.asElement as TypeElement, type.typeArguments)
			ArrayType:
				new GenArrayType(type.componentType)
			PrimitiveType:
				new GenPrimitiveType(type.kind)
			WildcardType:
				new GenWildcardType(type.extendsBound, type.superBound)
			default:
				null
		}
		if (annotatedType === null) {
			return type
		}
		// The added annotations (written in the template) replace existing ones of the same annotation type, since
		// non-repeatable annotations must not occur twice. Example: @A SrcType, where SrcType is a Gen* type @A String.
		val addedAnnotationTypes = annotations.map[annotationType.qualifiedName.toString].toSet
		val existingAnnotations = if (type instanceof GenTypeMirror)
				type.annotationMirrors.filter[!addedAnnotationTypes.contains(annotationType.qualifiedName.toString)]
			else
				emptyList
		annotatedType.annotationMirrors = (existingAnnotations + annotations).toList
		annotatedType
	}

	/**
	 * The type of a getter or setter generated for a field of the given type (rule 5).
	 * <p>
	 * Type-use annotations that are only applicable to types (target TYPE_USE and maybe TYPE_PARAMETER) qualify the type,
	 * for example JSpecify's Nullable. They are kept, as for the accessors of records. Type-use annotations that are also
	 * applicable to declarations are rather metadata of the property, for example Bean Validation's Valid in
	 * {@code List<@Valid Child>}. They are removed, since frameworks evaluate them on the field and on the getter. For example,
	 * Hibernate Validator would validate the elements twice. This is the same criterion as for rule 2.
	 */
	def TypeMirror accessorType(TypeMirror fieldType) {
		fieldType.withoutAnnotationsApplicableToDeclarations
	}

	/**
	 * Returns the type without the type-use annotations that are applicable to declarations, at any position. Returns the
	 * type itself if there are none.
	 */
	private def TypeMirror withoutAnnotationsApplicableToDeclarations(TypeMirror type) {
		if (!(type instanceof GenTypeMirror)) {
			// Only Gen* types carry type-use annotations that are rendered.
			return type
		}
		val annotations = (type as GenTypeMirror).annotationMirrors
		val keptAnnotations = annotations.filter[!applicableToDeclarations].toList
		var changed = keptAnnotations.size != annotations.size

		val GenTypeMirror result = switch type {
			GenUnresolvedType: {
				val args = type.typeArguments.map[withoutAnnotationsApplicableToDeclarations]
				changed = changed || !args.elementsIdentical(type.typeArguments)
				new GenUnresolvedType(type.qualifiedName, type.innerClass, args)
			}
			GenDeclaredType: {
				val args = type.typeArguments.map[withoutAnnotationsApplicableToDeclarations]
				changed = changed || !args.elementsIdentical(type.typeArguments)
				new GenDeclaredType(type.asElement as TypeElement, args)
			}
			GenArrayType: {
				val component = type.componentType.withoutAnnotationsApplicableToDeclarations
				changed = changed || component !== type.componentType
				new GenArrayType(component)
			}
			GenWildcardType: {
				val extendsBound = type.extendsBound?.withoutAnnotationsApplicableToDeclarations
				val superBound = type.superBound?.withoutAnnotationsApplicableToDeclarations
				changed = changed || extendsBound !== type.extendsBound || superBound !== type.superBound
				new GenWildcardType(extendsBound, superBound)
			}
			GenPrimitiveType:
				new GenPrimitiveType(type.kind)
			default:
				null
		}
		if (result === null || !changed) {
			return type
		}
		result.annotationMirrors = keptAnnotations
		result
	}

	private def boolean elementsIdentical(List<? extends TypeMirror> list1, List<? extends TypeMirror> list2) {
		list1.size == list2.size && (0 ..< list1.size).forall[list1.get(it) === list2.get(it)]
	}

	/**
	 * Whether the annotation is applicable to declarations. TYPE_PARAMETER does not count, since type qualifiers usually
	 * include it (for example, the ones of the Checker Framework). If the annotation type cannot be determined, the
	 * annotation is considered as type qualifier and kept.
	 */
	private def boolean isApplicableToDeclarations(AnnotationMirror annotation) {
		val target = annotation.annotationType?.asElement?.getAnnotation(Target)
		target !== null && target.value.exists[it != ElementType.TYPE_USE && it != ElementType.TYPE_PARAMETER]
	}

	private def boolean containsTypeUseAnnotations(TypeMirror type) {
		if (type === null) {
			false
		} else if (!type.annotationMirrors.empty) {
			true
		} else {
			switch type {
				ArrayType: type.componentType.containsTypeUseAnnotations
				DeclaredType: type.typeArguments.exists[containsTypeUseAnnotations]
				WildcardType:
					(type.extendsBound !== null && type.extendsBound.containsTypeUseAnnotations) ||
						(type.superBound !== null && type.superBound.containsTypeUseAnnotations)
				default: false
			}
		}
	}

	/**
	 * Checks it the type refers to a function. If so, the function is called and the resulting type mirror is returned.
	 */
	def private TypeMirror resolveTypeFunctionIfNecessary(DeclaredType type) {

		if (!type.isError) {
			
			val TypeElement te = type.asTypeElement
			
			// if it is a function, call it and return the resulting type
			val function = createFunctionRule(te);

			if (function !== null) {
				return scope[
					// if the type function has type arguments, resolve them 				
					val resolvedTypeArgs = type.typeArguments.map[resolveType(true)];

					if (function instanceof AbstractFunctionRule<?> &&
						(function as AbstractFunctionRule<?>).mustBeCalledWithParams) {
						// The type function accepts parameters (for example, a @Switch). Call the function with the resolved type args
						asTypeMirror(te, (function as AbstractFunctionRule<?>).evalWithParams(resolvedTypeArgs))
					} else {
						// The type function does not accept parameters. If there are some, use only the raw type of the function result 
						// and append the parameters. 
						val raw = asTypeMirror(te, function.apply)
						if (resolvedTypeArgs.nullOrEmpty) {
							raw
						} else {
							getDeclaredType(raw.asElement, resolvedTypeArgs.map[resolveType(true)])
						}
					}

				]

			}
		}

		type
	}

	private def TypeMirror asTypeMirror(TypeElement typeFunction, Object result) {
		if (result === null || result instanceof TypeMirror) {
			result as TypeMirror
		} else {
			reportRuleError('''«typeFunction.qualifiedName» cannot be used as type since it's result is not a TypeMirror but «result».''')
			null
		}
	}

}
