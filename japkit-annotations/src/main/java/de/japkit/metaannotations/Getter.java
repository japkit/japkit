package de.japkit.metaannotations;

import java.lang.annotation.Documented;

import javax.lang.model.element.Modifier;

/**
 * Generates a getter for the field.
 * <p>
 * The return type is the type of the field. Type-use annotations of the field type are taken over if they are only
 * applicable to types (for example, JSpecify's {@code @Nullable}), as for the accessors of records. Type-use
 * annotations that are also applicable to declarations (for example, Bean Validation's {@code @Valid} in
 * {@code List<@Valid Child>}) are not taken over: they are metadata of the property and frameworks evaluate them on
 * the field as well as on the getter. For example, Hibernate Validator would validate the elements twice. To generate
 * them on the getter nevertheless, write the getter as template method. Declaration annotations of the field are not
 * taken over either; use {@link #annotations()} for annotations of the getter.
 */
@Documented
public @interface Getter {
	/**
	 * By default, this rule is active. To switch it on or of case by case, a
	 * boolean expression can be used here.
	 * 
	 * @return
	 */
	String cond() default "";

	/**
	 * The expression language for the cond expression.
	 * 
	 * @return
	 */
	String condLang() default "";

	/**
	 * As an alternative to the cond expression, a boolean function can be
	 * called.
	 * 
	 * @return
	 */
	Class<?>[] condFun() default {};

	Modifier[] modifiers() default { Modifier.PUBLIC };

	Annotation[] annotations() default {};

	/**
	 * @return true means, the "get" / "is" prefix is omitted.
	 */
	boolean fluent() default false;

	/**
	 * Names of code fragments to surround the return expression.
	 */
	String[] surroundReturnExprFragments() default {};

	/**
	 * @return names of the fragments to surround the generated code body.
	 */
	String[] surroundingFragments() default {};

	/**
	 * @return names of the fragments to be inserted before the generated code
	 *         body.
	 */
	String[] beforeFragments() default {};

	/**
	 * @return names of the fragments to be inserted before the generated code
	 *         body.
	 */
	String[] afterFragments() default {};

	/**
	 * @return an expression to create the JavaDoc comment
	 */
	String commentExpr() default "";

	/**
	 * @return the expression language for commentExpr
	 */
	String commentLang() default "";
}
