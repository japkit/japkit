package de.japkit.test.members.common.typeannotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.AnnotatedArrayType;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.AnnotatedWildcardType;
import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;

import jakarta.validation.Valid;

import de.japkit.test.members.common.typeannotations.annotations.DeclarationAndTypeUseMarker;
import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker;

/**
 * Type-use annotations of templates that are read from class files. The TypeUseTemplate is compiled with the main
 * sources, while TypeUseClassFileExample is compiled with the test sources. Covers each kind of type position once.
 */
class TypeUseClassFileTest {

	@Test
	void generatesAnnotationsOfTemplateTypes() throws NoSuchFieldException {
		AnnotatedParameterizedType type = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("templateAnnotated"));
		assertNotNull(type.getAnnotation(TypeUseMarker.class));
		assertNotNull(type.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
		assertNotNull(fieldType("annotatedPrimitive").getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsAtArrayAndWildcardPositions() throws NoSuchFieldException {
		AnnotatedArrayType array = assertInstanceOf(AnnotatedArrayType.class, fieldType("annotatedArray"));
		assertNotNull(array.getAnnotation(TypeUseMarker.class));
		assertNotNull(array.getAnnotatedGenericComponentType().getAnnotation(TypeUseMarker.class));

		AnnotatedWildcardType wildcard = assertInstanceOf(AnnotatedWildcardType.class,
				firstTypeArgument("annotatedWildcard"));
		assertNotNull(wildcard.getAnnotation(TypeUseMarker.class));
		assertNotNull(wildcard.getAnnotatedUpperBounds()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsOfMethodReturnAndParameterTypes() throws NoSuchMethodException {
		Method method = TypeUseClassFileExampleGen.class.getDeclaredMethod("annotatedMethod", List.class);
		assertNotNull(method.getAnnotatedReturnType().getAnnotation(TypeUseMarker.class));
		AnnotatedParameterizedType parameterType = assertInstanceOf(AnnotatedParameterizedType.class,
				method.getAnnotatedParameterTypes()[0]);
		assertNotNull(parameterType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsOnSupertypes() {
		assertNotNull(TypeUseClassFileExampleGen.class.getAnnotatedSuperclass().getAnnotation(TypeUseMarker.class));
		AnnotatedParameterizedType comparable = assertInstanceOf(AnnotatedParameterizedType.class,
				TypeUseClassFileExampleGen.class.getAnnotatedInterfaces()[0]);
		assertNotNull(comparable.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void evaluatesAnnotationValuesAndAnnotationTemplates() throws NoSuchFieldException {
		assertEquals("TypeUseClassFileExample",
				firstTypeArgument("evaluatedAnnotationValue").getAnnotation(TypeUseMarker.class).value());

		AnnotatedType validElement = firstTypeArgument("validElements");
		assertEquals(TypeUseClassFileExample.class, validElement.getType());
		assertNotNull(validElement.getAnnotation(Valid.class));
	}

	@Test
	void takesOverAnnotationsOfTypeSwitchCasesConditionally() throws NoSuchFieldException {
		assertNotNull(firstTypeArgument("sourceRootSwitched").getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNull(firstTypeArgument("sourceNestedSwitched").getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void doesNotTakeOverAnnotationsOfSourceTypes() throws NoSuchFieldException {
		assertNull(fieldType("sourceRoot").getAnnotation(TypeUseMarker.class));
	}

	@Test
	void restrictsAnnotationTemplatesToTypesOfGivenKindsOfDeclarations() throws NoSuchFieldException, NoSuchMethodException {
		assertNotNull(firstTypeArgument("validOnlyInFieldType").getAnnotation(Valid.class));
		Method getter = TypeUseClassFileExampleGen.class.getDeclaredMethod("getValidOnlyInFieldType");
		assertNull(assertInstanceOf(AnnotatedParameterizedType.class, getter.getAnnotatedReturnType())
				.getAnnotatedActualTypeArguments()[0].getAnnotation(Valid.class));
	}

	private AnnotatedType firstTypeArgument(String fieldName) throws NoSuchFieldException {
		return assertInstanceOf(AnnotatedParameterizedType.class, fieldType(fieldName))
				.getAnnotatedActualTypeArguments()[0];
	}

	private AnnotatedType fieldType(String name) throws NoSuchFieldException {
		return TypeUseClassFileExampleGen.class.getDeclaredField(name).getAnnotatedType();
	}
}
