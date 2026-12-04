package de.japkit.test.members.common.typeannotations;

import java.util.List;

import de.japkit.test.members.common.typeannotations.annotations.TypeUseMarker;

@TypeUseTrigger
public class TypeUseExample {
	private List<@TypeUseMarker List<@TypeUseMarker String>> sourceNested;

	private @TypeUseMarker List<String> sourceRoot;

	private int sourcePrimitive;

	private String[] sourceArray;
}