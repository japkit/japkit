package de.japkit.model;

import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVisitor;
import javax.lang.model.type.WildcardType;

/**
 * A generated wildcard type. Used to carry type-use annotations.
 */
public class GenWildcardType extends GenTypeMirror implements WildcardType {
	private TypeMirror extendsBound;

	private TypeMirror superBound;

	/**
	 * @param extendsBound the upper bound or null
	 * @param superBound the lower bound or null
	 */
	public GenWildcardType(final TypeMirror extendsBound, final TypeMirror superBound) {
		if (extendsBound != null && superBound != null) {
			throw new IllegalArgumentException("A wildcard cannot have both an upper and a lower bound.");
		}
		this.extendsBound = extendsBound;
		this.superBound = superBound;
	}

	@Override
	public <R extends Object, P extends Object> R accept(final TypeVisitor<R, P> v, final P p) {
		return v.visitWildcard(this, p);
	}

	@Override
	public TypeKind getKind() {
		return TypeKind.WILDCARD;
	}

	@Override
	public TypeMirror getExtendsBound() {
		return extendsBound;
	}

	@Override
	public TypeMirror getSuperBound() {
		return superBound;
	}

	@Override
	public String toString() {
		if (extendsBound != null) {
			return "? extends " + extendsBound;
		}
		if (superBound != null) {
			return "? super " + superBound;
		}
		return "?";
	}
}
