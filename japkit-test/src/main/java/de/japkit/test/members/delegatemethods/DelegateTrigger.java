package de.japkit.test.members.delegatemethods;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

import de.japkit.metaannotations.Trigger;

/**
 * The trigger annotation for the example. Refers to the template describing the
 * class to be generated.
 */
@Documented
@Trigger(template = DelegateTemplate.class)
@Target(ElementType.TYPE)
public @interface DelegateTrigger {
	/**
	 * All trigger annotations in japkit must have this annotation value.
	 *
	 * @return true means, it is a copy of the original annotation.
	 */
	boolean shadow() default false;
}
