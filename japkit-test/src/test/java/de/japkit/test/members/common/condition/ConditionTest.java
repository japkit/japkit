package de.japkit.test.members.common.condition;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class ConditionTest {

	public void conditonTrueTest() {
		ConditionExampleTrueGen gen = new ConditionExampleTrueGen();

		asList(gen.someField1, gen.someField2, gen.someMethod(), gen.someFieldInTemplate, gen.someMethodInTemplate(),
				new ConditionExampleTrueGen.SomeInnerClass());
	}

	@Test
	public void conditonFalseTest() {
		Class<?> genClass = new ConditionExampleFalseGen().getClass();
		assertEquals(0, genClass.getDeclaredFields().length, "Shall have no fields.");
		assertEquals(0, genClass.getDeclaredMethods().length, "Shall have no methods");
		assertEquals(0, genClass.getDeclaredClasses().length, "Shall have no inner classes");
	}
}
