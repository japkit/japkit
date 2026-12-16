package de.japkit.test.members.delegatemethods;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

/**
 * Tests that @DelegateMethods on @Field generates a delegating method that
 * calls the delegate field.
 */
public class DelegateMethodsTest {

	@Test
	public void test() throws Exception {
		DelegateExampleGen gen = new DelegateExampleGen();
		Field greeterField = DelegateExampleGen.class.getDeclaredField("greeter");
		greeterField.setAccessible(true);
		greeterField.set(gen, (Greeter) name -> "Hello " + name);

		assertEquals("Hello World", gen.greet("World"));
	}

}
