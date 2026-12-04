package de.japkit.test.members.common.typeannotations;

import java.util.List;

import de.japkit.annotationtemplates.BeanValidationAnnotationTemplatesGen.Valid_;
import de.japkit.annotations.RuntimeMetadata;
import de.japkit.functions.SrcType;
import de.japkit.metaannotations.Clazz;
import de.japkit.metaannotations.DefaultCase;
import de.japkit.metaannotations.Field;
import de.japkit.metaannotations.Getter;
import de.japkit.metaannotations.Matcher;
import de.japkit.metaannotations.Method;
import de.japkit.metaannotations.Setter;
import de.japkit.metaannotations.Switch;
import de.japkit.metaannotations.classselectors.ClassSelector;
import de.japkit.metaannotations.classselectors.ClassSelectorKind;
import de.japkit.metaannotations.classselectors.GeneratedClass;
import de.japkit.test.members.common.typeannotations.annotations.DeclarationAndTypeUseMarker;
import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker;
import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker_;

/**
 * Type-use annotations written in the template are generated. As for annotations of template elements, annotation
 * values are evaluated and annotation templates are applied. Type-use annotations of source types are not taken over.
 * <p>
 * Type-use annotations on the superclass and on interfaces are generated as well.
 * <p>
 * Fields can also be declared in the Clazz annotation, without template element. Then, the type of the source element is
 * used without its type-use annotations.
 */
@Clazz(fields = @Field(src = "#{src.declaredFields.findByName('sourceNested')}", nameExpr = "#{src.simpleName}WithoutTemplate"))
@RuntimeMetadata
public class TypeUseTemplate extends @TypeUseMarker TypeUseBase implements @TypeUseMarker Comparable<@TypeUseMarker String> {
	/**
	 * A field for each field of the annotated class. The type-use annotations of the source field types are not taken
	 * over.
	 */
	@Field(src = "#{src.enclosedElements.stream().filter(e -> e.kind == 'FIELD').toList()}")
	private SrcType $name$;

	/**
	 * Again a field for each field of the annotated class. A type-use annotation on a type function applies to the type
	 * it resolves to, also if it is an array or a primitive type. The type-use annotations of the source field types are
	 * still not taken over.
	 */
	@Field(src = "#{src.enclosedElements.stream().filter(e -> e.kind == 'FIELD').toList()}")
	private @TypeUseMarker SrcType $name$Annotated;

	/** Type-use annotations on the type and on type arguments. */
	@Field
	private @TypeUseMarker List<@TypeUseMarker String> templateAnnotated;

	/**
	 * A type-use annotation on a type function applies to the type it resolves to. Here, the result is
	 * {@code List<@TypeUseMarker TypeUseExample>}.
	 */
	@Field
	private List<@TypeUseMarker SrcType> typeFunctionAnnotated;

	/** Type-use annotation on a primitive type. */
	@Field
	private @TypeUseMarker int annotatedPrimitive;

	/** Type-use annotations on the element type and on the array type. */
	@Field
	private @TypeUseMarker String @TypeUseMarker [] annotatedArray;

	/**
	 * In a multi-dimensional array, the first annotated dimension is the outermost array type. Here, String[][] is
	 * annotated with TypeUseMarker and String[] with DeclarationAndTypeUseMarker.
	 */
	@Field
	private String @TypeUseMarker [] @DeclarationAndTypeUseMarker [] annotatedMultiDimensionalArray;

	/** Type-use annotations on a wildcard and its bound. */
	@Field
	private List<@TypeUseMarker ? extends @TypeUseMarker CharSequence> annotatedWildcard;

	/**
	 * java.util.List is already imported. Thus, java.awt.List is generated with its qualified name. The type-use
	 * annotation is placed directly before the simple name then.
	 */
	@Field
	private java.awt.@TypeUseMarker List qualifiedName;

	/** Occupies the simple name Entry, so that Map.Entry cannot be imported. */
	@Field
	private de.japkit.test.members.common.typeannotations.other.Entry otherEntry;

	/**
	 * Map.Entry is generated as nested type of the imported Map. The type-use annotation is placed directly before the
	 * simple name of the nested type.
	 */
	@Field
	private java.util.Map.@TypeUseMarker Entry<String, String> nestedType;

	/**
	 * An annotation that is applicable to fields and types is an annotation of the field and of its type. It is
	 * generated only once.
	 */
	@Field
	@DeclarationAndTypeUseMarker
	private String declarationAndTypeAnnotated;

	/** Type-use annotations on the return type and on the parameter types of a method. */
	@Method(bodyCode = "return values;")
	public @TypeUseMarker List<@TypeUseMarker String> annotatedMethod(List<@TypeUseMarker String> values) {
		return values;
	}

	/** Annotations that are applicable to methods, parameters and types are generated only once, too. */
	@Method(bodyCode = "return value;")
	@DeclarationAndTypeUseMarker
	public String declarationAndTypeAnnotatedMethod(@DeclarationAndTypeUseMarker String value) {
		return value;
	}

	/**
	 * In code bodies, types are rendered without type-use annotations, since those are not allowed at all positions
	 * in code. Here, the method returns the rendered type of the source field sourceNested.
	 */
	@Method(bodyCode = "return \"#{src.declaredFields.findByName('sourceNested').asType().code}\";")
	public String typeInCode() {
		return null;
	}

	/**
	 * Getters and setters get the type of the field including its type-use annotations (also if they are on the
	 * outermost type).
	 */
	@Field(getter = @Getter, setter = @Setter)
	private @TypeUseMarker List<@TypeUseMarker String> withAccessors;

	/**
	 * Type-use annotations that are also applicable to declarations (like Bean Validation's Valid) are rather metadata of
	 * the property than of the type. Frameworks evaluate them on the field and on the getter. Thus, they are not taken
	 * over into the types of getters and setters. Here, the getter returns {@code List<@TypeUseMarker String>}.
	 */
	@Field(getter = @Getter, setter = @Setter)
	private List<@TypeUseMarker @DeclarationAndTypeUseMarker String> propertyMetadataWithAccessors;

	/**
	 * An annotation on a field declaration that is applicable to types, too (like Bean Validation's NotNull), belongs to
	 * the field. Thus, it is not taken over into the types of the getter and the setter.
	 */
	@Field(getter = @Getter, setter = @Setter)
	@DeclarationAndTypeUseMarker
	private String declarationAnnotatedWithAccessors;

	/**
	 * The type of a source element taken over by a type function from a generated element (here, the field
	 * templateAnnotated generated above) keeps the type-use annotations that have been taken over from the template.
	 */
	@Field(src = "#{genClass.declaredFields.findByName('templateAnnotated')}")
	private SrcType $name$FromGenerated;

	/**
	 * An annotation written on a type function reference replaces an annotation of the same type that the result already
	 * has (here, TypeUseMarker of the generated field templateAnnotated). Non-repeatable annotations must not occur twice.
	 */
	@Field(src = "#{genClass.declaredFields.findByName('templateAnnotated')}")
	private @TypeUseMarker("reference") SrcType $name$Reannotated;

	/**
	 * A getter for a boolean field is named isXxx. Annotated primitive types are supported when japkit compares types
	 * for this.
	 */
	@Field(getter = @Getter, setter = @Setter)
	private @TypeUseMarker boolean annotatedFlag;

	/**
	 * The types of the cases of a type switch are written in the template. Thus, their type-use annotations are taken
	 * over. Since the case fields themselves are not generated, this also applies to annotations that are applicable to
	 * declarations, too (like Bean Validation's Valid). This allows to generate such annotations conditionally: here,
	 * only for the source field sourceRoot.
	 */
	@Field(src = "#{src.enclosedElements.stream().filter(e -> e.kind == 'FIELD').toList()}")
	private List<typeSwitch> $name$Switched;

	@Switch
	static class typeSwitch {
		@isSourceRoot
		@DeclarationAndTypeUseMarker
		String annotatedCase;

		@DefaultCase
		String dflt;
	}

	@Matcher(name = "sourceRoot")
	@interface isSourceRoot {
	}

	/** A type-use annotation on a reference to the generated class itself. */
	@Field
	private List<@TypeUseMarker GeneratedClass> generatedClass;

	/**
	 * A type-use annotation on a reference to another generated class, which might not have been generated yet.
	 */
	@Field
	private List<@TypeUseMarker ReferencedGeneratedClass> otherGeneratedClass;

	@ClassSelector(kind = ClassSelectorKind.FQN, expr = "de.japkit.test.members.common.typeannotations.TypeUseReferencedExampleGen")
	@interface ReferencedGeneratedClass {
	}

	/**
	 * As for annotations of template elements, expressions in annotation values are evaluated. Here, the value is
	 * "TypeUseExample".
	 */
	@Field
	private List<@TypeUseMarker("$src.simpleName$") String> evaluatedAnnotationValue;

	/**
	 * Annotation templates can be used on types, if their target annotation can be used on types. Here, the condition is
	 * true.
	 */
	@Field
	private List<@TypeUseMarker_(_cond = "#{src.simpleName == 'TypeUseExample'}", value_expr = "#{src.simpleName}") String> annotationTemplateConditionTrue;

	/** Here, the condition of the annotation template is false. Thus, no annotation is generated. */
	@Field
	private List<@TypeUseMarker_(_cond = "#{false}") String> annotationTemplateConditionFalse;

	/**
	 * An annotation template on a field declaration whose target annotation can be used on types is also an annotation
	 * of the field type. The resulting annotation is generated only once.
	 */
	@Field
	@TypeUseMarker_
	private String annotationTemplateOnField;

	/**
	 * The annotation templates generated by japkit-annotationtemplates can be used on types, if their target annotation
	 * can be used on types. Here, Valid_ generates {@code List<@Valid TypeUseExample>}.
	 */
	@Field
	private List<@Valid_ SrcType> validElements;

	/** Valid_ on a field declaration generates Valid once. */
	@Field
	@Valid_
	private List<String> validField;

	@Method(bodyCode = "return 0;")
	@Override
	public int compareTo(String o) {
		return 0;
	}
}