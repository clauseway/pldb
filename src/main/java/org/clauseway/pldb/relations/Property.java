package org.clauseway.pldb.relations;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Property<T> {
	/** IDENTITY only, as a relation's namespace is: two authors' columns of one name stay two columns. */
	private final String namespace;
	private final String name;
	private final boolean indexed;
	private final boolean ground;

	public static <T> Property<T> of(String name) {
		return of("", name);
	}

	public static <T> Property<T> of(String namespace, String name) {
		return new Property<>(namespace, name, false, false);
	}

	public Property<T> indexed() {
		return new Property<T>(namespace, name, true, ground);
	}

	public Property<T> ground() {
		return new Property<T>(namespace, name, indexed, true);
	}

	@Override
	public String toString() {
		String access = (indexed ? "i" : "") + (ground ? "g" : "");
		return name + (access.isEmpty() ? "" : "_" + access);
	}
}
