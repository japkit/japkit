package de.japkit.test.members.common.typeannotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

import de.japkit.metaannotations.Trigger;

/**
 * Triggers generation of a class that exercises type-use annotation handling.
 */
@Documented
@Trigger(template = TypeUseTemplate.class)
@Target(ElementType.TYPE)
public @interface TypeUseTrigger {
	boolean shadow() default false;
}
