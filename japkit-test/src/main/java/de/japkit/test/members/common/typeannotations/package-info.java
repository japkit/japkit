/**
 * Type-use annotations written in the template, for example on type arguments, array dimensions, wildcards or type
 * functions, are generated. For example, a template field of type {@code List<@Valid SrcType>} results in a field of
 * type {@code List<@Valid Xyz>}.
 * <p>
 * As for annotations of template elements, expressions in annotation values are evaluated and annotation templates
 * can be used, if their target annotation can be used on types. For example,
 * {@code List<@Valid_(_cond = "...") SrcType>} generates {@code @Valid} conditionally.
 * <p>
 * Type-use annotations of source types, for example of the field types of the annotated class, are not taken over.
 * <p>
 * Getters and setters generated for a field have the type of the field including the type-use annotations that are
 * only applicable to types (for example, JSpecify's {@code @Nullable}), as record accessors do. Type-use annotations
 * that are also applicable to declarations (for example, {@code @Valid}, which Bean Validation evaluates on the field and
 * on the getter) are only generated on the field.
 * <p>
 * With javac 21, the compiler only provides type-use annotations of templates that are read from class files (for
 * example, from a jar) if the option {@code -XDaddTypeAnnotationsToSymbol=true} is set (JDK-8225377). Since JDK 22,
 * this is the default. Without the option, these annotations are silently missing in the generated code. The Eclipse
 * compiler is not affected.
 */
package de.japkit.test.members.common.typeannotations;