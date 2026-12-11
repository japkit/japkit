package de.japkit.processor

import de.japkit.model.TypeUseAnnotations
import de.japkit.services.ElementsExtensions
import de.japkit.services.ExtensionRegistry
import de.japkit.services.TypesExtensions
import de.japkit.services.TypesRegistry
import java.lang.annotation.ElementType
import java.util.Collection
import java.util.List
import java.util.Map
import java.util.Set
import javax.lang.model.element.AnnotationMirror
import javax.lang.model.element.AnnotationValue
import javax.lang.model.element.Element
import javax.lang.model.element.ElementKind
import javax.lang.model.element.ExecutableElement
import javax.lang.model.element.Modifier
import javax.lang.model.element.PackageElement
import javax.lang.model.element.TypeElement
import javax.lang.model.element.TypeParameterElement
import javax.lang.model.element.VariableElement
import javax.lang.model.type.ArrayType
import javax.lang.model.type.DeclaredType
import javax.lang.model.type.ErrorType
import javax.lang.model.type.TypeMirror
import javax.lang.model.type.WildcardType
import org.apache.commons.text.StringEscapeUtils
import org.eclipse.xtend2.lib.StringConcatenation

import static extension de.japkit.util.MoreCollectionExtensions.*
import javax.lang.model.util.SimpleTypeVisitor8
import javax.lang.model.type.PrimitiveType
import javax.lang.model.type.NoType

class JavaEmitter implements de.japkit.model.EmitterContext {

	extension TypesRegistry typesRegistry = ExtensionRegistry.get(TypesRegistry)
	extension TypesExtensions = ExtensionRegistry.get(TypesExtensions)
	extension ElementsExtensions = ExtensionRegistry.get(ElementsExtensions)

	def CharSequence importIfPossibleAndGetNameForCode(TypeElement te, String shortName, String fqn) {
		if (importIfPossible(shortName, fqn)) {
			shortName
		} else if (te !== null && te.enclosingElement instanceof TypeElement) {
			// If it is an inner class that cannot be imported, try to import the enclosing class
			val enclosing = te.enclosingElement as TypeElement;
			importIfPossibleAndGetNameForCode(enclosing, enclosing.simpleName.toString,
				enclosing.qualifiedName.toString) + "." + shortName;
		} else {
			fqn
		}
	}

	def importIfPossible(String shortName, String fqn) {
		if(shortName == fqn) {
			//No Import necessary.
			//Especially for unresolved types, that might be the case
			return true;
		}
		if (!imports.containsKey(shortName) && !isShadowedOrDeclared(currentTypeElement.get, shortName)) {
			imports.put(shortName, fqn)
		}
		fqn.equals(imports.get(shortName)) || isDeclaredAndVisible(currentTypeElement.get, shortName, fqn);
	}

	// Is there any type with the same short name declared in the namespace or in enclosing namespaces? 
	// If so, there should be no import statement.
	def boolean isShadowedOrDeclared(TypeElement namespace, String shortName) {
		namespace.declaredTypes.exists[simpleName.toString.equals(shortName)] ||
			namespace.enclosingElement instanceof TypeElement &&
				isShadowedOrDeclared(namespace.enclosingElement as TypeElement, shortName)
	}

	// Is the type defined in the namespace or in enclosing namespaces and it is not shadowed? If so, the short name can be used to refer to the type.
	def boolean isDeclaredAndVisible(TypeElement namespace, String shortName, String fqn) {
		val candidate = namespace.declaredTypes.findFirst[simpleName.toString.equals(shortName)]

		if (candidate === null) {
			namespace.enclosingElement instanceof TypeElement &&
				isDeclaredAndVisible(namespace.enclosingElement as TypeElement, shortName, fqn)
		} else if (candidate.qualifiedName.toString.equals(fqn)) {
			true;
		} else
			false;

	}

	// key is short name, value is fqn
	public val Map<String, String> imports = newHashMap()

	TypeElement rootTypeElement;

	new(TypeElement rootTypeElement) {
		this.rootTypeElement = rootTypeElement;
	}

	/**
	 * creates the code for the compilation unit for one type element.
	 */
	def compilationUnit() {
		val packageName = rootTypeElement.enclosingPackageName

		val typeDecl = code(rootTypeElement) // Note: This registers the required imports
		'''
			package «packageName»;
			«importStatements(rootTypeElement)»
			
			«typeDecl»
		'''
	}

	def importStatements(TypeElement rootTypeElement) {
		val fqnsToImport = imports.filter [ shortName, fqn |
			!fqn.isImplicitelyImported && !fqn.equals('''«rootTypeElement.qualifiedName».«shortName»'''.toString) // No import statements for inner types
		].values

		val fqnsToImportOrdered = orderImports(fqnsToImport)

		'''
			«FOR i : fqnsToImportOrdered»
				import «i»;
			«ENDFOR»
		'''
	}

	def boolean isImplicitelyImported(String fqn) {
		// java.lang.*
		fqn.startsWith("java.lang.") && !fqn.substring("java.lang.".length).contains('.')
	}

	// TODO: Make configurable
	public val importOrder = #['java.', 'javax.', 'org.', 'com.', '*']

	public val importGroupsLongestFirst = newTreeSet([String s1, String s2|-s1.length.compareTo(s2.length)]) => [
		addAll(importOrder)
	]

	def List<String> orderImports(Collection<String> fqnsToImport) {
		val fqnsToImportByGroup = newHashMap
		fqnsToImport.forEach [ fqn |
			val group = importGroupsLongestFirst.findFirst[fqn.startsWith(it)] ?: '*'
			fqnsToImportByGroup.getOrCreateSortedSet(group).add(fqn)
		]
		importOrder.map[fqnsToImportByGroup.get(it) ?: emptySet].flatten.toList
	}

	ThreadLocal<TypeElement> currentTypeElement = new ThreadLocal<TypeElement>();

	def dispatch CharSequence code(TypeElement typeElement) {
		try {
			currentTypeElement.set(typeElement)
			switch typeElement.kind {
				case ElementKind.CLASS: codeForClass(typeElement)
				case ElementKind.INTERFACE: codeForInterface(typeElement)
				case ElementKind.ENUM: codeForEnum(typeElement)
				case ElementKind.ANNOTATION_TYPE: codeForAnnotationType(typeElement) // TODO
				default: unknownElement(typeElement)
			}

		} finally {
			currentTypeElement.remove();
		}
	}

	def codeForInterface(extension TypeElement element) {
		'''
			«element.docCommentCode»
			«element.annotationsCode»
			«element.modifiersCode»interface «simpleName» «element.typeParamsCode»«element.codeForInterfaces»{
				«element.enclosedElementsCode»
			}
		'''
	}

	def codeForAnnotationType(extension TypeElement element) {
		'''
			«element.docCommentCode»
			«element.annotationsCode»
			«element.modifiersCode»@interface «simpleName» {
				«element.enclosedElementsCode»
			}
		'''
	}

	def codeForClass(extension TypeElement element) {

		'''
			«element.docCommentCode»
			«element.annotationsCode»
			«element.modifiersCode»class «simpleName» «element.typeParamsCode»«element.codeForSuper»«element.codeForInterfaces»{
				«element.enclosedElementsCode»
			}
		'''
	}

	def codeForEnum(extension TypeElement element) {
		val enumConstants = enclosedElements.filter[kind == ElementKind.ENUM_CONSTANT]
		val classBodyDeclarations = enclosedElements.filter[kind != ElementKind.ENUM_CONSTANT]
		'''
			«element.docCommentCode»
			«element.annotationsCode»
			«element.modifiersCode»enum «simpleName» «element.codeForInterfaces»{
				«FOR ec : enumConstants SEPARATOR ',\n'»
					«ec.docCommentCode»
					«ec.annotationsCode»
					«ec.simpleName»
				«ENDFOR»«IF !classBodyDeclarations.empty»;
				«ENDIF»
				«enclosedElementsCode(classBodyDeclarations)»
			}
		'''
	}

	def dispatch docCommentCode(de.japkit.model.GenElement element) {
		if (element.comment === null) '''''' else '''/** «element.comment» */'''
	}

	def dispatch docCommentCode(Element element) {
		''''''
	}

	def codeForInterfaces(TypeElement e) {
		val keyword = if(e.kind == ElementKind.INTERFACE) "extends " else "implements "
		'''«FOR i : e.interfaces BEFORE keyword SEPARATOR ', ' AFTER ' '»«i.declarationTypeRef(ElementType.TYPE)»«ENDFOR»'''
	}

	def codeForSuper(TypeElement e) {
		'''«IF e.superclass !== null && e.superclass.qualifiedName != "java.lang.Object"»extends «e.superclass.declarationTypeRef(ElementType.TYPE)» «ENDIF»'''
	}

	def dispatch CharSequence code(extension VariableElement field) {
		if (kind != ElementKind.FIELD) {
			throw new IllegalArgumentException('''Only fields are allowed here, not «kind». VariableElement: «field»''')
		}

		val type = asType
		val constantExpr = field.constantExpressionCode?.toString
		'''
			«field.docCommentCode»
			«field.annotationsCode»
			«field.modifiersCode»«type.declarationTypeRef(ElementType.FIELD, field)» «simpleName»«IF !constantExpr.nullOrEmpty» = «constantExpr»«ENDIF»;
		'''

	}

	def dispatch constantExpressionCode(VariableElement field) {
		field.constantValue?.constantExpression
	}

	def dispatch constantExpressionCode(de.japkit.model.GenField field) {
		field.constantExpr?.code(this)
	}

	def dispatch CharSequence code(extension ExecutableElement ee) {
		switch ee.kind {
			case ElementKind.METHOD: codeForMethod(ee)
			case ElementKind.CONSTRUCTOR: codeForConstructor(ee)
			case ElementKind.STATIC_INIT: codeForStaticInitializer(ee)
			case ElementKind.INSTANCE_INIT: codeForInstanceInitializer(ee)
			default: unknownElement(ee)
		}
	}

	def codeForInstanceInitializer(ExecutableElement element) {
		''''''
	}

	def codeForStaticInitializer(ExecutableElement element) {
		''''''
	}

	def codeForConstructor(extension ExecutableElement e) {
		'''
			«e.docCommentCode»
			«e.annotationsCode»
			«e.modifiersCode»«e.typeParamsCode»«enclosingElement.simpleName»«e.codeForParameters»«e.codeForThrows»«block(e.codeForBody)»
		'''
	}

	def codeForMethod(extension ExecutableElement e) {
		val body = if (e.abstract || enclosingElement.kind == ElementKind.INTERFACE) {
				";"
			} else if (enclosingElement.kind == ElementKind.ANNOTATION_TYPE) {
				'''«IF e.defaultValue  !== null» default «e.defaultValue.annotationValueCode»«ENDIF»;'''
			} else {
				'''«block(e.codeForBody)»'''
			}

		'''
			«e.docCommentCode»
			«e.annotationsCode»
			«e.modifiersCode»«e.typeParamsCode»«returnType.declarationTypeRef(ElementType.METHOD, e)» «simpleName»«e.codeForParameters»«e.codeForThrows»«body»
		'''
	}

	def codeForThrows(ExecutableElement e) {
		'''«FOR ex : e.thrownTypes BEFORE ' throws ' SEPARATOR ', ' AFTER ' '»«ex.declarationTypeRef(ElementType.METHOD)»«ENDFOR»'''
	}

	def dispatch codeForBody(de.japkit.model.GenExecutableElement e) {
		if (e.body !== null) {
			e.body.code(this)
		} else {
			'''throw new UnsupportedOperationException("Method not implemented");'''
		}
	}

	def dispatch codeForBody(ExecutableElement e) {
		'''throw new UnsupportedOperationException("Method not implemented");'''
	}

	def block(CharSequence statements) {
		'''
			{
				«statements»
			}
		'''
	}

	def codeForParameters(ExecutableElement ee) {
		codeListInlineOrWithLinebreaks(ee.parameters.map[codeForParameter].toList, '(', ',', ')')
	}

	def codeForParameter(extension VariableElement p) {
		'''«p.annotationsCodeInline»«p.modifiersCode»«asType.declarationTypeRef(ElementType.PARAMETER, p)» «simpleName»'''
	}

	def dispatch CharSequence code(Element element) {
		unknownElement(element);
	}

	/**
	 * Type reference for use in code. Type-use annotations are not rendered here, since they are not allowed
	 * in all code positions (for example, static member access).
	 */
	override typeRef(TypeMirror type) {
		typeRef(type, null, emptySet)
	}

	/**
	 * Type reference for declarations, including type-use annotations. Annotations restricted to the types of other
	 * kinds of declarations are omitted (_inTypesOf, see TypeUseAnnotations.isGeneratedIn).
	 * 
	 * @param declarationKind the kind of declaration whose type is rendered
	 */
	def private declarationTypeRef(TypeMirror type, ElementType declarationKind) {
		typeRef(type, declarationKind, emptySet)
	}

	/**
	 * Type reference for the type of a field, method or parameter. In addition, an annotation of the declaration is not
	 * repeated at the leftmost type position, since an annotation on a declaration also applies to its type (JLS 9.7.4).
	 * Non-repeatable annotations must not occur twice there. TypeResolver already omits the declaration annotations of
	 * template elements; this covers annotations added to the element in other ways (annotation mappings,
	 * copyAnnotations, manual overrides).
	 */
	def private declarationTypeRef(TypeMirror type, ElementType declarationKind, Element declaringElement) {
		typeRef(type, declarationKind, declaringElement.annotationMirrors.map[annotationType.qualifiedName.toString].toSet)
	}

	/**
	 * @param declarationKind the kind of declaration whose type is rendered. Null for types in code: then, type-use
	 * annotations are not rendered, since they are not allowed in all code positions.
	 */
	def private CharSequence typeRef(TypeMirror type, ElementType declarationKind,
		Set<String> annotationsToOmitAtLeftmostPosition) {
		if (type === null)
			// for null use "Object". Method return types won't be null, but NoType.VOID
			"Object"
		else
			type.accept(new SimpleTypeVisitor8<CharSequence, Boolean>() {

				override defaultAction(TypeMirror type, Boolean leftmost) {
					'''/* Unsuported type: «type.toString» */ Object'''
				}

				override CharSequence visitPrimitive(PrimitiveType type, Boolean leftmost) {
					val annotations = typeAnnotationsCode(type, declarationKind, leftmost, annotationsToOmitAtLeftmostPosition)
					'''«IF !annotations.empty»«annotations» «ENDIF»«type.kind.toString.toLowerCase»'''
				}

				override CharSequence visitNoType(NoType type, Boolean leftmost) {
					type.kind.toString.toLowerCase
				}

				override CharSequence visitDeclared(DeclaredType type, Boolean leftmost) {
					val rawType = if (type.erasure.isError) {
							// The type itself is an error type
							val simpleName = type.erasure.simpleNameForErrorType
//			if(simpleName.contains('.')){
//				throw new IllegalArgumentException('''Error type name «simpleName» is unexpectedly qualified.''');
//			}
							val fqn = typesRegistry.tryToGetFqnForErrorType(type.erasure)
							importIfPossibleAndGetNameForCode(null, simpleName, fqn)
						} else {
							// One of the type args is an error type
							val te = type.erasure.asTypeElement

							importIfPossibleAndGetNameForCode(te, te.simpleName.toString, te.qualifiedName.toString)
						}
					val annotations = typeAnnotationsCode(type, declarationKind, leftmost, annotationsToOmitAtLeftmostPosition)
					// In a qualified name, type-use annotations must be placed directly before the simple name.
					val annotatedRawType = if (annotations.empty) {
							rawType
						} else {
							val name = rawType.toString
							val simpleNameStart = name.lastIndexOf('.') + 1
							'''«name.substring(0, simpleNameStart)»«annotations» «name.substring(simpleNameStart)»'''
						}
					'''«annotatedRawType»«FOR a : type.typeArguments BEFORE '<' SEPARATOR ', ' AFTER '>'»«a.accept(this, false)»«ENDFOR»'''
				}

				override CharSequence visitError(ErrorType type, Boolean leftmost) {
					visitDeclared(type, leftmost)
				}

				override CharSequence visitWildcard(WildcardType type, Boolean leftmost) {
					val annotations = typeAnnotationsCode(type, declarationKind, false, annotationsToOmitAtLeftmostPosition)
					val wildcard = '''«IF !annotations.empty»«annotations» «ENDIF»?'''
					if (type.extendsBound !== null) {
						'''«wildcard» extends «type.extendsBound.accept(this, false)»'''
					} else if (type.superBound !== null) {
						'''«wildcard» super «type.superBound.accept(this, false)»'''
					} else {
						wildcard
					}
				}

				override CharSequence visitArray(ArrayType type, Boolean leftmost) {
					// In "String @A [] @B []", @A belongs to the outermost array type. Thus, the dimensions are rendered
					// from outside to inside after the element type.
					val dimensionAnnotations = newArrayList
					var TypeMirror elementType = type
					while (elementType instanceof ArrayType) {
						dimensionAnnotations.add(
							typeAnnotationsCode(elementType, declarationKind, false, annotationsToOmitAtLeftmostPosition))
						elementType = elementType.componentType
					}
					'''«elementType.accept(this, leftmost)»«FOR annotations : dimensionAnnotations» «IF !annotations.empty»«annotations» «ENDIF»[]«ENDFOR»'''
				}

			}, true);
	}

	override staticTypeRef(TypeMirror type) {
		if (type === null) {
			"void"
		} else {
			val te = if(type.isDeclared) type.asTypeElement else null;
			importIfPossibleAndGetNameForCode(te, type.simpleName.toString, type.qualifiedName.toString)
		}
	}

	override importIfPossible(DeclaredType type) {
		importIfPossible(type.simpleName.toString, type.qualifiedName.toString)
	}

	def staticTypeRef(TypeElement type) {
		importIfPossibleAndGetNameForCode(type, type.simpleName.toString, type.qualifiedName.toString)
	}

	def private enclosedElementsCode(Element element) {
		enclosedElementsCode(element.enclosedElements)
	}

	def private enclosedElementsCode(Iterable<? extends Element> enclosedelements) {

		'''
			«FOR e : enclosedelements»
				«e.code»
				
			«ENDFOR»
		'''
	}

	def private modifiersCode(Element element) {
		// In javax.lang.model.element.Modifier the enum constants are declared in the suggested source code order for modifiers.
		// Thus, we sort by ordinal number.
		val orderedModifiers = element.modifiers.sortBy[ordinal]
		'''«FOR m : orderedModifiers SEPARATOR ' ' AFTER ' '»«m»«ENDFOR»'''
	}

	def private annotationsCode(Element element) {
		'''
			«FOR a : element.annotationMirrors»
				«a.annotationCode»
			«ENDFOR»
		'''
	}

	def private annotationsCodeInline(Element element) {
		'''«FOR a : element.annotationMirrors SEPARATOR ' ' AFTER ' '»«a.annotationCode»«ENDFOR»'''
	}

	/**
	 * The type-use annotations of the type that are generated in the type of the given kind of declaration.
	 * 
	 * @param declarationKind the kind of declaration. Null for types in code (no type-use annotations).
	 * @param leftmost whether the type is at the leftmost position of the declaration's type
	 * @param annotationsToOmitAtLeftmostPosition the annotation types of the declaration itself
	 */
	def private String typeAnnotationsCode(TypeMirror type, ElementType declarationKind, boolean leftmost,
		Set<String> annotationsToOmitAtLeftmostPosition) {
		if (declarationKind === null) {
			return ""
		}
		type.annotationMirrors.filter [
			TypeUseAnnotations.isGeneratedIn(it, declarationKind) &&
				!(leftmost && annotationsToOmitAtLeftmostPosition.contains(annotationType.qualifiedName.toString))
		].map[annotationCode.toString].join(' ')
	}

	def CharSequence annotationCode(AnnotationMirror a) {
		val typeName = staticTypeRef(a.annotationType)
		val values = a.elementValues.entrySet
		val elementValuePairs = if (values.empty) {
				""
			} else if (values.size == 1 && values.head.key.simpleName.contentEquals("value")) {
				'''(«values.head.value.annotationValueCode»)'''
			} else {
				val avCode = values.map[av|'''«av.key.simpleName» = «av.value.annotationValueCode»'''].toList
				codeListInlineOrWithLinebreaks(avCode, '(', ',', ')')
			}

		'''@«typeName»«elementValuePairs»'''
	}

	def codeListInlineOrWithLinebreaks(Iterable<? extends CharSequence> codeList, String before, String separator,
		String after) {
		'''«before»«codeListInlineOrWithLinebreaks(codeList, separator)»«after»'''
	}

	def codeListInlineOrWithLinebreaks(Iterable<? extends CharSequence> codeList, String separator) {
		val codeLength = codeList.map[length].reduce[l1, l2|l1 + l2] ?: 0

		val sc = new StringConcatenation()

		sc.append(if (codeLength < 150) {
			'''«FOR c : codeList SEPARATOR separator+' '»«c»«ENDFOR»'''
		} else {
			'''«FOR c : codeList SEPARATOR separator+StringConcatenation.DEFAULT_LINE_DELIMITER»«c»«ENDFOR»'''
		}, "\t\t")
		sc
	}

	def dispatch CharSequence annotationValueCode(AnnotationValue value) {
		value.value.annotationValueCode
	}

	def dispatch CharSequence annotationValueCode(String value) {
		// buggy. Ein zeilenumbruch zu viel im letzten teilstring...
		// if(value.length>50)
		// value.split("\\r?\\n").map['''"«StringEscapeUtils.escapeJava(it)»\n"'''].join("+\n")
		// else
		'''"«StringEscapeUtils.escapeJava(value)»"'''
	}

	def dispatch CharSequence annotationValueCode(TypeMirror type) {
		'''«staticTypeRef(type)».class'''
	}

	def dispatch CharSequence annotationValueCode(VariableElement ve) {
		'''«staticTypeRef(ve.enclosingElement as TypeElement)».«ve.simpleName»'''
	}

	def dispatch CharSequence annotationValueCode(AnnotationMirror a) {
		'''«a.annotationCode»'''
	}

	def dispatch CharSequence annotationValueCode(Void a) {
		'''null'''
	}

	def dispatch CharSequence annotationValueCode(List<? extends AnnotationValue> values) {
		if (values.size == 1) {
			values.head.annotationValueCode
		} else {
			val avCode = values.map[annotationValueCode].toList
			codeListInlineOrWithLinebreaks(avCode, '{', ',', '}')

		}
	}

	def dispatch CharSequence annotationValueCode(Object value) {
		'''«value»'''
	}

	def dispatch Iterable<? extends TypeParameterElement> typeParams(Element e) {
		throw new UnsupportedOperationException('''«e» does not support type parameters''');
	}

	def dispatch typeParams(TypeElement e) {
		e.typeParameters
	}

	def dispatch typeParams(ExecutableElement e) {
		e.typeParameters
	}

	def typeParamsCode(Element e) {
		'''«FOR tpe : e.typeParams BEFORE '<' SEPARATOR ', ' AFTER '> '»«tpe.typeParamCode»«ENDFOR»'''
	}

	def typeParamCode(TypeParameterElement tpe) {
		'''«tpe.simpleName»«tpe.boundsCode»'''
	}

	def boundsCode(TypeParameterElement tpe) {
		val bounds = tpe.bounds.filter[it.qualifiedName != 'java.lang.Object']
		'''«FOR b : bounds BEFORE ' extends ' SEPARATOR ' & '»«b.declarationTypeRef(ElementType.TYPE_PARAMETER)»«ENDFOR»'''
	}

	def private unknownElement(Element element) {
		// TODO: Warning or Error
		'''/**unsupported element: «element»
		*/
		'''
	}

	def isAbstract(Element e) {
		e.modifiers.contains(Modifier.ABSTRACT)
	}

	def enclosingPackageName(TypeElement typeElement) {
		val enclosingElement = typeElement.enclosingElement
		if (enclosingElement === null || !(enclosingElement instanceof PackageElement)) {
			throw new IllegalArgumentException('''Enclosing element of «typeElement.simpleName» is not a package but «enclosingElement»''');
		}
		val packageName = (enclosingElement as PackageElement).qualifiedName
		if (packageName === null || packageName.length == 0) {
			throw new IllegalArgumentException('''Default package not supported: «typeElement.simpleName»''')
		}
		packageName
	}

}
