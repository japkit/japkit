package de.japkit.test.members.delegatemethods;

import de.japkit.metaannotations.Clazz;
import de.japkit.metaannotations.DelegateMethods;
import de.japkit.metaannotations.Field;

/**
 * The template for the example: a field with delegate methods.
 */
@Clazz
public class DelegateTemplate {

	@Field(delegateMethods = @DelegateMethods)
	private Greeter greeter;
}
