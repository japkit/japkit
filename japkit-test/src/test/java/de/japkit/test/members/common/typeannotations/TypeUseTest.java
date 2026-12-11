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
import java.lang.reflect.ParameterizedType;
import java.util.List;

import org.junit.jupiter.api.Test;

import jakarta.validation.Valid;

import de.japkit.test.members.common.typeannotations.annotations.DeclarationAndTypeUseMarker;
import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker;

class TypeUseTest {

	@Test
	void doesNotTakeOverAnnotationsOfSourceTypes() throws NoSuchFieldException {
		AnnotatedParameterizedType sourceNested = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("sourceNested"));
		AnnotatedParameterizedType nestedList = assertInstanceOf(AnnotatedParameterizedType.class,
				sourceNested.getAnnotatedActualTypeArguments()[0]);
		assertNull(nestedList.getAnnotation(TypeUseMarker.class));
		assertNull(nestedList.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));

		assertNull(fieldType("sourceRoot").getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsOfTemplateTypes() throws NoSuchFieldException {
		AnnotatedParameterizedType templateType = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("templateAnnotated"));
		assertNotNull(templateType.getAnnotation(TypeUseMarker.class));
		assertNotNull(templateType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));

		assertNotNull(fieldType("annotatedPrimitive").getAnnotation(TypeUseMarker.class));
		assertNotNull(fieldType("qualifiedName").getAnnotation(TypeUseMarker.class));
	}

	@Test
	void appliesAnnotationOfTypeFunctionToItsResult() throws NoSuchFieldException {
		AnnotatedParameterizedType type = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("typeFunctionAnnotated"));
		AnnotatedType typeArgument = type.getAnnotatedActualTypeArguments()[0];
		assertEquals(TypeUseExample.class, typeArgument.getType());
		assertNotNull(typeArgument.getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsAtArrayAndWildcardPositions() throws NoSuchFieldException {
		AnnotatedArrayType arrayType = assertInstanceOf(AnnotatedArrayType.class, fieldType("annotatedArray"));
		assertNotNull(arrayType.getAnnotation(TypeUseMarker.class));
		assertNotNull(arrayType.getAnnotatedGenericComponentType().getAnnotation(TypeUseMarker.class));

		AnnotatedArrayType outerArray = assertInstanceOf(AnnotatedArrayType.class,
				fieldType("annotatedMultiDimensionalArray"));
		assertNotNull(outerArray.getAnnotation(TypeUseMarker.class));
		AnnotatedType innerArray = outerArray.getAnnotatedGenericComponentType();
		assertNotNull(innerArray.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNull(innerArray.getAnnotation(TypeUseMarker.class));

		AnnotatedParameterizedType parameterized = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("annotatedWildcard"));
		AnnotatedWildcardType wildcard = assertInstanceOf(AnnotatedWildcardType.class,
				parameterized.getAnnotatedActualTypeArguments()[0]);
		assertNotNull(wildcard.getAnnotation(TypeUseMarker.class));
		assertNotNull(wildcard.getAnnotatedUpperBounds()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesDeclarationAndTypeUseAnnotationOnce() throws NoSuchFieldException {
		// A repeated, non-repeatable annotation would not compile. So, compiling the generated class is part of the test.
		java.lang.reflect.Field field = TypeUseExampleGen.class.getDeclaredField("declarationAndTypeAnnotated");
		assertNotNull(field.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(field.getAnnotatedType().getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsOfMethodReturnAndParameterTypes() throws NoSuchMethodException {
		Method method = TypeUseExampleGen.class.getDeclaredMethod("annotatedMethod", List.class);

		AnnotatedParameterizedType returnType = assertInstanceOf(AnnotatedParameterizedType.class,
				method.getAnnotatedReturnType());
		assertNotNull(returnType.getAnnotation(TypeUseMarker.class));
		assertNotNull(returnType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));

		AnnotatedParameterizedType parameterType = assertInstanceOf(AnnotatedParameterizedType.class,
				method.getAnnotatedParameterTypes()[0]);
		assertNotNull(parameterType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void evaluatesAnnotationValuesAndAnnotationTemplates() throws NoSuchFieldException {
		assertEquals("TypeUseExample", firstTypeArgument("evaluatedAnnotationValue").getAnnotation(TypeUseMarker.class).value());

		TypeUseMarker fromAnnotationTemplate = firstTypeArgument("annotationTemplateConditionTrue")
				.getAnnotation(TypeUseMarker.class);
		assertNotNull(fromAnnotationTemplate);
		assertEquals("TypeUseExample", fromAnnotationTemplate.value());

		assertNull(firstTypeArgument("annotationTemplateConditionFalse").getAnnotation(TypeUseMarker.class));

		assertNotNull(fieldType("annotationTemplateOnField").getAnnotation(TypeUseMarker.class));
	}

	@Test
	void appliesAnnotationOfTopLevelTypeFunctionToItsResult() throws NoSuchFieldException {
		AnnotatedParameterizedType nested = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("sourceNestedAnnotated"));
		assertNotNull(nested.getAnnotation(TypeUseMarker.class));
		// The annotations of the source type are still not taken over.
		AnnotatedParameterizedType nestedList = assertInstanceOf(AnnotatedParameterizedType.class,
				nested.getAnnotatedActualTypeArguments()[0]);
		assertNull(nestedList.getAnnotation(TypeUseMarker.class));
		assertNull(nestedList.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));

		assertEquals(int.class, fieldType("sourcePrimitiveAnnotated").getType());
		assertNotNull(fieldType("sourcePrimitiveAnnotated").getAnnotation(TypeUseMarker.class));

		AnnotatedArrayType array = assertInstanceOf(AnnotatedArrayType.class, fieldType("sourceArrayAnnotated"));
		assertNotNull(array.getAnnotation(TypeUseMarker.class));
		assertNull(array.getAnnotatedGenericComponentType().getAnnotation(TypeUseMarker.class));
	}

	@Test
	void rendersTypesInCodeWithoutAnnotations() {
		assertEquals("List<List<String>>", new TypeUseExampleGen().typeInCode());
	}

	@Test
	void generatesAnnotationsOnNestedTypeAndSupertypes() throws NoSuchFieldException {
		AnnotatedType nestedType = fieldType("nestedType");
		assertEquals(java.util.Map.Entry.class, ((ParameterizedType) nestedType.getType()).getRawType());
		assertNotNull(nestedType.getAnnotation(TypeUseMarker.class));

		assertNotNull(TypeUseExampleGen.class.getAnnotatedSuperclass().getAnnotation(TypeUseMarker.class));
		AnnotatedParameterizedType comparable = assertInstanceOf(AnnotatedParameterizedType.class,
				TypeUseExampleGen.class.getAnnotatedInterfaces()[0]);
		assertNotNull(comparable.getAnnotation(TypeUseMarker.class));
		assertNotNull(comparable.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesDeclarationAndTypeUseAnnotationOnceForMethodsAndParameters() throws NoSuchMethodException {
		Method method = TypeUseExampleGen.class.getDeclaredMethod("declarationAndTypeAnnotatedMethod", String.class);
		assertNotNull(method.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(method.getAnnotatedReturnType().getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(method.getParameters()[0].getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(method.getAnnotatedParameterTypes()[0].getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsForAccessorsOfAnnotatedField() throws NoSuchMethodException {
		Method getter = TypeUseExampleGen.class.getDeclaredMethod("getWithAccessors");
		AnnotatedParameterizedType getterType = assertInstanceOf(AnnotatedParameterizedType.class,
				getter.getAnnotatedReturnType());
		assertNotNull(getterType.getAnnotation(TypeUseMarker.class));
		assertNotNull(getterType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));

		Method setter = TypeUseExampleGen.class.getDeclaredMethod("setWithAccessors", List.class);
		AnnotatedParameterizedType setterType = assertInstanceOf(AnnotatedParameterizedType.class,
				setter.getAnnotatedParameterTypes()[0]);
		assertNotNull(setterType.getAnnotation(TypeUseMarker.class));
		assertNotNull(setterType.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void doesNotTakeOverDeclarationAnnotationsOfFieldIntoAccessors()
			throws NoSuchFieldException, NoSuchMethodException {
		assertNotNull(TypeUseExampleGen.class.getDeclaredField("declarationAnnotatedWithAccessors")
				.getAnnotation(DeclarationAndTypeUseMarker.class));

		Method getter = TypeUseExampleGen.class.getDeclaredMethod("getDeclarationAnnotatedWithAccessors");
		assertNull(getter.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNull(getter.getAnnotatedReturnType().getAnnotation(DeclarationAndTypeUseMarker.class));

		Method setter = TypeUseExampleGen.class.getDeclaredMethod("setDeclarationAnnotatedWithAccessors",
				String.class);
		assertNull(setter.getAnnotatedParameterTypes()[0].getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void doesNotTakeOverSourceAnnotationsForFieldsWithoutTemplateElement() throws NoSuchFieldException {
		AnnotatedParameterizedType type = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("sourceNestedWithoutTemplate"));
		AnnotatedParameterizedType nestedList = assertInstanceOf(AnnotatedParameterizedType.class,
				type.getAnnotatedActualTypeArguments()[0]);
		assertNull(nestedList.getAnnotation(TypeUseMarker.class));
		assertNull(nestedList.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void replacesAnnotationOfTypeFunctionResultByAnnotationOnReference() throws NoSuchFieldException {
		AnnotatedParameterizedType type = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("templateAnnotatedReannotated"));
		assertEquals("reference", type.getAnnotation(TypeUseMarker.class).value());
		assertNotNull(type.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void supportsAccessorsForAnnotatedPrimitive() throws NoSuchMethodException {
		Method getter = TypeUseExampleGen.class.getDeclaredMethod("isAnnotatedFlag");
		assertNotNull(getter.getAnnotatedReturnType().getAnnotation(TypeUseMarker.class));
		Method setter = TypeUseExampleGen.class.getDeclaredMethod("setAnnotatedFlag", boolean.class);
		assertNotNull(setter.getAnnotatedParameterTypes()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void takesOverAnnotationsOfTypeSwitchCasesConditionally() throws NoSuchFieldException {
		AnnotatedType annotatedCase = firstTypeArgument("sourceRootSwitched");
		assertEquals(String.class, annotatedCase.getType());
		assertNotNull(annotatedCase.getAnnotation(DeclarationAndTypeUseMarker.class));

		AnnotatedType defaultCase = firstTypeArgument("sourceNestedSwitched");
		assertEquals(String.class, defaultCase.getType());
		assertNull(defaultCase.getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void keepsAnnotationsOfGeneratedElementsTakenOverByTypeFunction() throws NoSuchFieldException {
		AnnotatedParameterizedType type = assertInstanceOf(AnnotatedParameterizedType.class,
				fieldType("templateAnnotatedFromGenerated"));
		assertNotNull(type.getAnnotation(TypeUseMarker.class));
		assertNotNull(type.getAnnotatedActualTypeArguments()[0].getAnnotation(TypeUseMarker.class));
	}

	@Test
	void generatesAnnotationsOnReferencesToGeneratedClasses() throws NoSuchFieldException {
		AnnotatedType generatedClass = firstTypeArgument("generatedClass");
		assertEquals(TypeUseExampleGen.class, generatedClass.getType());
		assertNotNull(generatedClass.getAnnotation(TypeUseMarker.class));

		AnnotatedType otherGeneratedClass = firstTypeArgument("otherGeneratedClass");
		assertEquals(TypeUseReferencedExampleGen.class, otherGeneratedClass.getType());
		assertNotNull(otherGeneratedClass.getAnnotation(TypeUseMarker.class));
	}

	@Test
	void appliesGeneratedAnnotationTemplatesOnTypes() throws NoSuchFieldException {
		AnnotatedType validElement = firstTypeArgument("validElements");
		assertEquals(TypeUseExample.class, validElement.getType());
		assertNotNull(validElement.getAnnotation(Valid.class));

		java.lang.reflect.Field validField = TypeUseExampleGen.class.getDeclaredField("validField");
		assertNotNull(validField.getAnnotation(Valid.class));
	}

	@Test
	void restrictsAnnotationTemplatesToTypesOfGivenKindsOfDeclarations() throws NoSuchFieldException, NoSuchMethodException {
		assertNotNull(firstTypeArgument("validOnlyInFieldType").getAnnotation(Valid.class));
		Method getter = TypeUseExampleGen.class.getDeclaredMethod("getValidOnlyInFieldType");
		assertNull(firstTypeArgument(getter.getAnnotatedReturnType()).getAnnotation(Valid.class));
		Method templateSetter = TypeUseExampleGen.class.getDeclaredMethod("setValidOnlyInFieldType", List.class);
		assertNull(firstTypeArgument(templateSetter.getAnnotatedParameterTypes()[0]).getAnnotation(Valid.class));

		assertNotNull(firstTypeArgument("validInFieldAndParameterTypes").getAnnotation(Valid.class));
		Method getter2 = TypeUseExampleGen.class.getDeclaredMethod("getValidInFieldAndParameterTypes");
		assertNull(firstTypeArgument(getter2.getAnnotatedReturnType()).getAnnotation(Valid.class));
		Method setter2 = TypeUseExampleGen.class.getDeclaredMethod("setValidInFieldAndParameterTypes", List.class);
		assertNotNull(firstTypeArgument(setter2.getAnnotatedParameterTypes()[0]).getAnnotation(Valid.class));
	}

	@Test
	void generatesAnnotationOfDeclarationAndTypeOnceIfAddedByAnnotationMapping()
			throws NoSuchFieldException, NoSuchMethodException {
		// A repeated, non-repeatable annotation would not compile. So, compiling the generated class is part of the test.
		java.lang.reflect.Field field = TypeUseExampleGen.class.getDeclaredField("mappedAndTypeAnnotated");
		assertNotNull(field.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(field.getAnnotatedType().getAnnotation(DeclarationAndTypeUseMarker.class));

		Method method = TypeUseExampleGen.class.getDeclaredMethod("mappedAndTypeAnnotatedParam", String.class);
		assertNotNull(method.getParameters()[0].getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(method.getAnnotatedParameterTypes()[0].getAnnotation(DeclarationAndTypeUseMarker.class));

		Method method2 = TypeUseExampleGen.class.getDeclaredMethod("mappedAndTypeAnnotatedMethod", String.class);
		assertNotNull(method2.getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNotNull(method2.getAnnotatedReturnType().getAnnotation(DeclarationAndTypeUseMarker.class));

		java.lang.reflect.Field array = TypeUseExampleGen.class.getDeclaredField("mappedAndTypeAnnotatedArray");
		assertNotNull(array.getAnnotation(DeclarationAndTypeUseMarker.class));
		AnnotatedArrayType arrayType = assertInstanceOf(AnnotatedArrayType.class, array.getAnnotatedType());
		assertNotNull(arrayType.getAnnotatedGenericComponentType().getAnnotation(DeclarationAndTypeUseMarker.class));
		assertNull(arrayType.getAnnotation(DeclarationAndTypeUseMarker.class));
	}

	@Test
	void restrictsAnnotationTemplatesToReturnTypesAndSupertypes() throws NoSuchFieldException, NoSuchMethodException {
		assertNull(firstTypeArgument("validOnlyInGetterType").getAnnotation(Valid.class));
		Method getter = TypeUseExampleGen.class.getDeclaredMethod("getValidOnlyInGetterType");
		assertNotNull(firstTypeArgument(getter.getAnnotatedReturnType()).getAnnotation(Valid.class));

		AnnotatedParameterizedType typeUseInterface = assertInstanceOf(AnnotatedParameterizedType.class,
				TypeUseExampleGen.class.getAnnotatedInterfaces()[1]);
		assertEquals(TypeUseInterface.class, ((ParameterizedType) typeUseInterface.getType()).getRawType());
		assertNotNull(typeUseInterface.getAnnotatedActualTypeArguments()[0].getAnnotation(Valid.class));
		assertNull(typeUseInterface.getAnnotatedActualTypeArguments()[1].getAnnotation(Valid.class));
	}

	@Test
	void restrictsAnnotationTemplatesAtAllPositions() throws NoSuchFieldException, NoSuchMethodException {
		AnnotatedParameterizedType fieldList = assertInstanceOf(AnnotatedParameterizedType.class,
				assertInstanceOf(AnnotatedParameterizedType.class, fieldType("nestedValidOnlyInFieldType"))
						.getAnnotatedActualTypeArguments()[1]);
		AnnotatedWildcardType fieldWildcard = assertInstanceOf(AnnotatedWildcardType.class,
				fieldList.getAnnotatedActualTypeArguments()[0]);
		assertNotNull(fieldWildcard.getAnnotatedUpperBounds()[0].getAnnotation(Valid.class));

		Method getter = TypeUseExampleGen.class.getDeclaredMethod("getNestedValidOnlyInFieldType");
		AnnotatedParameterizedType getterList = assertInstanceOf(AnnotatedParameterizedType.class,
				assertInstanceOf(AnnotatedParameterizedType.class, getter.getAnnotatedReturnType())
						.getAnnotatedActualTypeArguments()[1]);
		AnnotatedWildcardType getterWildcard = assertInstanceOf(AnnotatedWildcardType.class,
				getterList.getAnnotatedActualTypeArguments()[0]);
		assertNull(getterWildcard.getAnnotatedUpperBounds()[0].getAnnotation(Valid.class));

		assertNotNull(fieldType("arrayValidOnlyInFieldType").getAnnotation(Valid.class));
		Method arrayGetter = TypeUseExampleGen.class.getDeclaredMethod("getArrayValidOnlyInFieldType");
		assertNull(arrayGetter.getAnnotatedReturnType().getAnnotation(Valid.class));
	}

	@Test
	void keepsRestrictedAnnotationsInTypesOfGeneratedElements() throws NoSuchFieldException {
		assertNotNull(firstTypeArgument("validOnlyInFieldTypeCopy").getAnnotation(Valid.class));
		assertNotNull(firstTypeArgument("validOnlyInFieldTypeFromGetter").getAnnotation(Valid.class));
	}

	private AnnotatedType firstTypeArgument(AnnotatedType type) {
		return assertInstanceOf(AnnotatedParameterizedType.class, type).getAnnotatedActualTypeArguments()[0];
	}

	private AnnotatedType firstTypeArgument(String fieldName) throws NoSuchFieldException {
		return assertInstanceOf(AnnotatedParameterizedType.class, fieldType(fieldName)).getAnnotatedActualTypeArguments()[0];
	}

	private AnnotatedType fieldType(String name) throws NoSuchFieldException {
		return TypeUseExampleGen.class.getDeclaredField(name).getAnnotatedType();
	}
}