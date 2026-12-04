package de.japkit.test.members.common.typeannotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

import de.japkit.metaannotations.Trigger;

/**
 * Triggers generation of a class that is referenced by {@link TypeUseTemplate}
 * before it might have been generated.
 */
@Documented
@Trigger(template = TypeUseReferencedTemplate.class)
@Target(ElementType.TYPE)
public @interface TypeUseReferencedTrigger {
	boolean shadow() default false;
}