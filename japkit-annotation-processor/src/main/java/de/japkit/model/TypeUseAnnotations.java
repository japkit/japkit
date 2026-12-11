package de.japkit.model;

import java.lang.annotation.ElementType;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ErrorType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.WildcardType;

import de.japkit.services.ExtensionRegistry;
import de.japkit.services.TypesExtensions;

/**
 * Type-use annotations in the generated model.
 * <p>
 * The types of generated elements carry the type-use annotations taken over from templates (see the rules in
 * TypeResolver), independently of the declaration they are used for. Decisions that depend on the declaration are made
 * when the declaration is rendered (see JavaEmitter and {@link #isGeneratedIn}).
 */
public final class TypeUseAnnotations {

	private TypeUseAnnotations() {
	}

	/**
	 * Removes the type-use annotations of compiler types (javac / ECJ), at all positions. They come from the source code
	 * and are never taken over. Only Gen* types carry annotations taken over from templates. Called when a type is
	 * used in a generated element (field type, return type, parameter type, superclass, interfaces, thrown types,
	 * bounds).
	 * <p>
	 * Types are never mutated, since the same type is often used by several elements (for example, by a field and its
	 * getter). Changed types are rebuilt; types without changes are returned as they are.
	 */
	public static TypeMirror withoutCompilerAnnotations(TypeMirror type) {
		if (type == null) {
			return null;
		}
		List<? extends AnnotationMirror> keptAnnotations = type instanceof GenTypeMirror ? type.getAnnotationMirrors()
				: List.of();
		boolean annotationsChanged = keptAnnotations.size() != type.getAnnotationMirrors().size();

		switch (type.getKind()) {
		case DECLARED:
		case ERROR: {
			DeclaredType declaredType = (DeclaredType) type;
			List<TypeMirror> typeArgs = declaredType.getTypeArguments().stream()
					.map(TypeUseAnnotations::withoutCompilerAnnotations).collect(Collectors.toList());
			if (!annotationsChanged && identical(typeArgs, declaredType.getTypeArguments())) {
				return type;
			}
			if (type instanceof GenUnresolvedType) {
				GenUnresolvedType unresolved = (GenUnresolvedType) type;
				return annotated(new GenUnresolvedType(unresolved.qualifiedName(), unresolved.isInnerClass(), typeArgs),
						keptAnnotations);
			}
			if (type instanceof ErrorType) {
				// A compiler's error type cannot be rebuilt.
				return type;
			}
			TypeElement element = (TypeElement) declaredType.asElement();
			if (keptAnnotations.isEmpty()) {
				return typesExtensions().getDeclaredType(element, typeArgs.toArray(new TypeMirror[0]));
			}
			return annotated(new GenDeclaredType(element, typeArgs), keptAnnotations);
		}
		case ARRAY: {
			ArrayType arrayType = (ArrayType) type;
			TypeMirror componentType = withoutCompilerAnnotations(arrayType.getComponentType());
			if (!annotationsChanged && componentType == arrayType.getComponentType()) {
				return type;
			}
			if (keptAnnotations.isEmpty() && !(componentType instanceof GenTypeMirror)) {
				return typesExtensions().getArrayType(componentType);
			}
			return annotated(new GenArrayType(componentType), keptAnnotations);
		}
		case WILDCARD: {
			WildcardType wildcardType = (WildcardType) type;
			TypeMirror extendsBound = withoutCompilerAnnotations(wildcardType.getExtendsBound());
			TypeMirror superBound = withoutCompilerAnnotations(wildcardType.getSuperBound());
			if (!annotationsChanged && extendsBound == wildcardType.getExtendsBound()
					&& superBound == wildcardType.getSuperBound()) {
				return type;
			}
			if (keptAnnotations.isEmpty() && !(extendsBound instanceof GenTypeMirror)
					&& !(superBound instanceof GenTypeMirror)) {
				return typesExtensions().getWildcardType(extendsBound, superBound);
			}
			return annotated(new GenWildcardType(extendsBound, superBound), keptAnnotations);
		}
		default:
			if (type.getKind().isPrimitive() && annotationsChanged) {
				// Only compiler types lose annotations here, and they have no annotations to keep.
				return typesExtensions().getPrimitiveType(type.getKind());
			}
			// For example, type variables and void. Type-use annotations on type variables are not supported.
			return type;
		}
	}

	/**
	 * Whether a type-use annotation is generated in the type of the given kind of declaration. Annotations created by
	 * annotation templates can be restricted to the types of some kinds of declarations ({@code _inTypesOf}, see
	 * {@link GenAnnotationMirror#getInTypesOf()}).
	 * 
	 * @param declarationKind FIELD (field type), METHOD (return type and thrown types), PARAMETER (parameter type),
	 *            TYPE (superclass and interfaces) or TYPE_PARAMETER (bounds)
	 */
	public static boolean isGeneratedIn(AnnotationMirror annotation, ElementType declarationKind) {
		if (!(annotation instanceof GenAnnotationMirror)) {
			return true;
		}
		Set<ElementType> inTypesOf = ((GenAnnotationMirror) annotation).getInTypesOf();
		return inTypesOf.isEmpty() || inTypesOf.contains(declarationKind);
	}

	private static boolean identical(List<? extends TypeMirror> list1, List<? extends TypeMirror> list2) {
		if (list1.size() != list2.size()) {
			return false;
		}
		for (int i = 0; i < list1.size(); i++) {
			if (list1.get(i) != list2.get(i)) {
				return false;
			}
		}
		return true;
	}

	private static TypeMirror annotated(GenTypeMirror type, List<? extends AnnotationMirror> annotations) {
		type.setAnnotationMirrors(annotations);
		return type;
	}

	private static TypesExtensions typesExtensions() {
		return ExtensionRegistry.get(TypesExtensions.class);
	}
}
