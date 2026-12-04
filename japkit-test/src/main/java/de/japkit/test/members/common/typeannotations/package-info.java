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
 */
package de.japkit.test.members.common.typeannotations;