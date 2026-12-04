package de.japkit.test.members.common.typeannotations;

import java.util.List;

import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker;

/**
 * Same as {@link TypeUseExample}, but in the test sources. Thus, the template is read from class files, as it is the
 * case when templates are used from a jar.
 */
@TypeUseTrigger
public class TypeUseClassFileExample {
	private List<@TypeUseMarker List<@TypeUseMarker String>> sourceNested;

	private @TypeUseMarker List<String> sourceRoot;

	private int sourcePrimitive;

	private String[] sourceArray;
}
