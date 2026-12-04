package de.japkit.model;

import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeVisitor;

/**
 * A generated primitive type. Used to carry type-use annotations.
 */
public class GenPrimitiveType extends GenTypeMirror implements PrimitiveType {
	private TypeKind kind;

	/**
	 * @param kind the kind of the primitive type
	 */
	public GenPrimitiveType(final TypeKind kind) {
		if (!kind.isPrimitive()) {
			throw new IllegalArgumentException(kind + " is not a primitive type kind.");
		}
		this.kind = kind;
	}

	@Override
	public <R extends Object, P extends Object> R accept(final TypeVisitor<R, P> v, final P p) {
		return v.visitPrimitive(this, p);
	}

	@Override
	public TypeKind getKind() {
		return kind;
	}

	@Override
	public String toString() {
		return kind.toString().toLowerCase();
	}
}
