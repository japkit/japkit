# Architecture notes

This document records implementation details that are useful when extending japkit. It complements the user-facing examples in `japkit-test` and the workspace-level Copilot instructions.

## Processing pipeline

`JapkitProcessor` processes trigger annotations in compiler rounds. For each trigger it creates a `TriggerAnnotationRule`, which resolves the template and delegates to class/template rules. Member rules then evaluate their configured expressions and build the generated type. Elements that depend on types that are not available yet are deferred to a later round.

The processor reinitializes its registered services and clears rule, type, and element caches at the start of each round. Do not retain compiler-model elements or rules across rounds: those objects can be invalidated by the compiler.

## Rules and evaluation context

Rules translate japkit meta-annotations into operations on the generated model. `RuleFactory` creates and caches rules; `AbstractRule` establishes the current rule context; and `MemberRuleSupport` centralizes common member behavior such as source selection, conditions, naming, modifiers, annotation mappings, comments, and dependent members.

Rules and helpers obtain stateful processor services through `ExtensionRegistry` rather than constructor injection. EL evaluation uses the active generation context and value stack, so changes to rule execution should preserve the existing scope and context boundaries.

## Generated model

The processor builds mutable `Gen*` implementations of `javax.lang.model` interfaces before emitting source. `GenElement` and `GenTypeMirror` both inherit annotation storage from `GenAnnotatedConstruct`. Generated elements and types are mixed with compiler (javac or ECJ) elements and types: a `GenField` can have a compiler `DeclaredType` as type, and a `GenDeclaredType` can have compiler types as type arguments.

## Where types of generated elements come from

`RuleUtils.createTypeRule` is the central type rule: an explicit type annotation value (`type`/`typeArgs`, `returnType`, ...) wins; otherwise the type of the template element is used; otherwise an optional default (usually the type of the source element). The type of the template element is resolved by `TypeResolver.resolveTemplateType`, all other types by `TypeResolver.resolveType` (see type-use annotations below).

| Generated type | Rule | Passes `TypeResolver`? |
|---|---|---|
| Field type | `FieldRule` → `createTypeRule` (template field type, `type`, or source type) | yes |
| Method return type | `MethodRule.createReturnTypeRule` → `createTypeRule` | yes |
| Parameter type | `ParamRule` → `createTypeRule` (template parameter, `@Param`, or source) | yes |
| Getter/setter types | `GetterSetterRules` → `createTypeRule` without template element (`FieldRule` passes none). The accessor is a dependent rule whose source element is the generated field, so the type of the generated field is used | yes |
| Superclass / interfaces | `ClassRule` (`superclass`, `interface1/2`), `TemplateRule` (template interfaces); afterwards `GenTypeElement.setSuperclass`/`addInterface` substitute type arguments | yes |
| Copied members (delegate methods, `GenExtensions.copyFrom`) | parameter and thrown types are copied from the source element via a type transformer; the return type and field types are resolved | partly |
| Behavior delegation (`BehaviorDelegationRule`) | types of generated classes (`asType()`) | no |
| Type parameters of templates (`GenTypeParameter`) | copied with their bounds as they are | no |
| Type functions (`SrcType`, `@Function`, `@Switch`, class selectors) | evaluated in `TypeResolver.resolveTypeFunctionIfNecessary`; class selectors resolve only `TEMPLATE` selections themselves | result is resolved by the caller |

Places that rebuild types (and must therefore keep type-use annotations if relevant): `TypeResolver` (arrays, wildcards, declared and unresolved types), `GenParameterizable.getDeclaredType`/`resolveTypeVariables`, `GenTypeElement.setSuperclass`/`addInterface`/`resolveTypeArgs`, `TypesExtensions.getDeclaredType`, `GenDeclaredType.erasure`, `GenExtensions.asMemberOf`.

`TypesExtensions.getDeclaredType` uses `GenDeclaredType` when a generated type or generated argument is involved, otherwise it delegates to the compiler's `Types`. `GenUnresolvedType` implements `ErrorType` but has kind `DECLARED`; checks for unresolved types must use `instanceof ErrorType` or the visitor (`visitError`), not only `TypeKind.ERROR`.

## Annotations of generated elements

`RuleUtils.createAnnotationMappingRules` builds the annotation rule of a member, parameter or class when the rule is constructed (rules are cached by `RuleFactory`); it is applied per generated element:

1. Start with the annotations the element already has.
2. Copy the annotations of the template element, except japkit annotations (`GenExtensions.isJapkitAnnotation`) and annotation templates (`@AnnotationTemplate`). Values are transformed by `templateAnnotationValueTransformer`: `TypeMirror`s are resolved, `$...$` expressions in strings are evaluated.
3. Apply the annotation mappings of the meta-annotation (`annotations = @Annotation(...)`), then the annotation templates on the template element.

`AnnotationMappingRule` has two constructors: one for `@Annotation` mappings (`cond`, `src`, `mode`, `values`, `copyAnnotations`, `copyAnnotationsFromPackages` – copied from the current source element, never from the template) and one for annotation templates (`_cond`, `_src`, and one `AnnotationValueMappingRule` per member of the target annotation: `$name$`, `$name$_expr`, `$name$_cond`, `$name$_` for nested annotation templates). Annotation templates use `AnnotationMode.JOIN_LIST`. Values are coerced to the member type by `ElementsExtensions.coerceAnnotationValue` (strings to classes or enum constants, iterables to arrays). Errors are reported at the root annotated element of an `AnnotationAndParent`, otherwise at the rule's meta element, and always at the current annotated class.

`japkit-annotationtemplates` runs japkit on itself: `@AnnotationTemplates(targetAnnotations = ...)` triggers `AnnotationTemplatesTemplate`, which generates an annotation template `X_` per target annotation `X`.

## Type-use annotations

Type-use annotations follow the native-template principle: annotations written on types in the template are generated; annotations of source types are not taken over. Explicitly copying annotations of source types is not supported yet.

Principle: what does not depend on the declaration whose type it is, is decided in the model; what depends on it, is decided when the declaration is rendered. The same type is often used for several declarations (for example, by a field, its getter and a setter written as template method), and types are derived from generated elements (for example, an accessor gets the type of the generated field). Thus, the model keeps the annotations with their restrictions, and the emitter applies them per declaration.

### How annotations get into `Gen*` types (`TypeResolver`)

Only `Gen*` types carry type-use annotations taken over from templates. This happens only in `TypeResolver` (see the comment there):

1. **Template types:** Annotations written on the type of a template element are taken over (`TypeResolver.resolveTemplateType`, used by `createTypeRule` for the template type, by `TemplateRule` for template interfaces and by `CaseRule` for the cases of a type `@Switch`). They are treated like the annotations of template elements (`RuleUtils.templateTypeAnnotations`: no japkit annotations, values transformed, annotation templates applied including their conditions; those annotation template rules have no meta element). Since the cases of a type switch can have conditions, this allows to generate type-use annotations conditionally, for example `@Valid` only for nested DTOs.
2. **Declaration annotations:** If the template element is generated itself (field, method, parameter), an annotation in declaration position whose target includes declaration contexts and `TYPE_USE` (for example, Bean Validation's `@NotNull`) belongs to its declaration. Per JLS 9.7.4 it applies to the declaration and to the type, and the compiler reports it as annotation of the template element and of the leftmost type position (for arrays: the innermost element type). It is generated as annotation of the element, but not taken over into the type. Annotations only applicable to types (for example, JSpecify's `@Nullable`) are not element annotations and stay with the type. Elements that are not generated themselves (superclass, interfaces, cases of a type switch) have no declaration to which the annotation could belong; there, it stays with the type.
3. **Everything else:** `TypeResolver.resolveType` never takes over annotations of compiler types: types from the source (including the source type fallback of `createTypeRule`), results of type functions computed from the source (`SrcType`, `@Function`), types of copied members, annotation values. For a type function, only the annotations written on the type function reference in the template are added to its result (`List<@Valid SrcType>`). They replace annotations of the same annotation type that the result already has, since non-repeatable annotations must not occur twice.
4. **Once taken over, always kept:** Annotations of `Gen*` types (including their `_inTypesOf` restriction) are kept whenever the type is resolved or rebuilt again – by `TypeResolver` (type arguments, arrays, re-resolved unresolved types), `GenParameterizable.getDeclaredType` and `GenTypeElement.setSuperclass`/`addInterface`. For example, the getter of a generated field and a type function returning the type of a generated element get the same annotations.

### In the model: annotations of compiler types are removed

When a type is set as field type, return type, parameter type, superclass, interface, thrown type or type parameter bound of a generated element, the model setters (`GenVariableElement.setType`, `GenExecutableElement.setReturnType`/`addThrownType`, `GenTypeElement.setSuperclass`/`addInterface`, `GenTypeParameter.addBound`, also when type variables are resolved) remove the type-use annotations of compiler types (javac/ECJ), at all positions (type arguments, arrays, wildcard bounds; `TypeUseAnnotations.withoutCompilerAnnotations`). They come from the source code (rule 3 above); also an annotation omitted by rule 2 is still contained in the compiler's type. This does not depend on the declaration. Types are never mutated, since the same type is often used by several elements; only types with annotations to remove are rebuilt.

### When rendering a declaration: `_inTypesOf` and declaration annotations

The emitter renders the type of a declaration with the type-use annotations of its `Gen*` types, except:

1. **`_inTypesOf`:** annotations restricted to the types of other kinds of declarations (`TypeUseAnnotations.isGeneratedIn`). Kinds: `FIELD` (field type), `METHOD` (return type and thrown types), `PARAMETER` (parameter type), `TYPE` (superclass and interfaces), `TYPE_PARAMETER` (bounds).
2. **The declaration wins:** at the leftmost type position (for arrays: the innermost element type), annotations that the declaration itself has, since an annotation on a declaration also applies to its type (JLS 9.7.4) and non-repeatable annotations must not occur twice. This complements rule 2 for annotations added to the element in other ways (annotation mappings, `copyAnnotations`, manual overrides).

Thus, the annotations of a type in the model (also seen by EL, for example `genElement.returnType.annotationMirrors`) can contain annotations that are not rendered for that declaration; restricted annotations carry their restriction (`GenAnnotationMirror.getInTypesOf`).

Apart from that, the emitter only handles the syntax: `EmitterContext.typeRef`, used for code bodies and by the EL property `code`, omits type-use annotations, since they are not allowed in all code positions; in qualified names, annotations are placed before the simple name (`java.awt.@A List`, `Map.@A Entry`); array dimensions are rendered from the outermost to the innermost array type (`String @Outer [] @Inner []`).

### Restricting annotations to kinds of declarations (`_inTypesOf`)

Whether a type-use annotation is wanted depends on the declaration whose type it is in. For example, Bean Validation evaluates `@Valid` on fields and on getters; with `List<@Valid Child>` in the types of a field and of its getter, Hibernate Validator 9.0 validates the elements almost twice (2n-1 validations for n elements, measured). In a Spring controller parameter `@RequestBody List<@Valid Dto>`, `@Valid` is wanted, though. Often, the same type is used for several declarations, and it is computed only once (for example, by a `@Var` with a type function). Thus, the decision cannot be made when computing the type, but only when the declaration is rendered.

Annotation templates used on a type in the template support `_inTypesOf` (`ElementType[]`, default: all kinds): the kinds of declarations in whose types the annotation is generated – `FIELD`, `METHOD`, `PARAMETER` and `TYPE` (see above). Example: `List<@Valid_(_inTypesOf = ElementType.FIELD) SrcType>` generates `@Valid` in the type of a field, but not in the types of its getter and setter, also if those are template methods. `AnnotationMappingRule` stores the restriction in the generated `GenAnnotationMirror`; it travels with the `Gen*` type (rule 4). `_inTypesOf` on an annotation template in declaration position (where it would have no effect) and unsupported kinds are reported as errors. `AnnotationTemplatesTemplate` generates `_inTypesOf` for annotation templates whose target annotation can be used on types; hand-written annotation templates may declare it.

Getters and setters (`@Getter`, `@Setter`) are no special case: they get the type of the generated field (see the table above), including its annotations and their restrictions, and the emitter renders it for a method or a parameter. Declaration annotations of the field are not taken over (only explicitly via the `annotations` attributes of `@Getter`/`@Setter`).

### Annotation templates and model types

`AnnotationTemplatesTemplate` adds `@Target` with all declaration contexts and `TYPE_USE` to `X_` if `X` can be used on types. Otherwise, `X_` has no `@Target` and can only be used on declarations.

`GenPrimitiveType` and `GenWildcardType` only exist to carry type-use annotations. The compiler's `Types` methods do not accept foreign `TypeMirror` implementations; `TypesExtensions` therefore handles them itself or passes the compiler's primitive type instead (`toCompilerType`). New delegations to `typeUtils` must consider this.
### Known limitations

- Annotations on type variables (`@A T`) and on bounds of template type parameters are not supported, since those types do not pass `TypeResolver`. Independently of annotations, generic template methods currently fail in templates with `@RuntimeMetadata` (`ElementsExtensions.uniqueSimpleName` does not support `TYPEVAR`).
- Annotations on enclosing types (`@A Outer.Inner`, where `@A` belongs to `Outer`) are not supported; `GenDeclaredType` has no annotated enclosing type.
- Rule 2 compares annotation types. If the same annotation type is written in declaration position and explicitly on the type (`@D("x") java.lang.@D("y") String`), the type annotation is omitted, too.
- Error types of the compiler cannot be rebuilt; if they carry type-use annotations from the source, those are not removed.
- Types are compared with `TypesExtensions.isSameType` (also `==` on `TypeMirror`s in Xtend, via `operator_equals`), which ignores type-use annotations. So rebuilt types and annotated `Gen*` types still match, for example when properties are matched to their fields, getters and setters.
## Emitter

`JavaEmitter` renders the generated model. Imports are tracked by simple name; `importIfPossibleAndGetNameForCode` returns the simple name if it can be imported without conflict or shadowing, otherwise tries to import the enclosing class of a nested type, otherwise returns the qualified name. Element annotations are emitted at element declaration sites (`annotationCode`, annotation types via `staticTypeRef`). Code bodies (`CodeBody.code(EmitterContext)`) receive the emitter as `EmitterContext`; in EL, `#{type.code}` uses `typeRef` (with type arguments, imports) and `#{type.name}` uses `staticTypeRef` (raw type).

## Rounds, deferral and unresolved types

Each round clears element, rule and type registry caches (`JapkitProcessor`). If a required type is not available yet, a `TypeElementNotFoundException` is thrown, the dependency is registered in `TypesRegistry` and the annotated class is deferred to the next round (`elementsToDeferToNextRoundFqns`). Class selectors and `createTypeRule` may instead return a `GenUnresolvedType` (an `ErrorType` with the qualified name). `TypesRegistry.asTypeElement` re-resolves it once the type exists; until then it returns a `GenUnresolvedTypeElement` that throws `TypeElementNotFoundException` only when details are requested. `TypeResolver` re-resolves error types (including `GenUnresolvedType`) when the type is required.

## javac and ECJ (Eclipse) differences

Eclipse with m2e/JDT APT is the primary IDE, so the processor must work with both compilers. Known differences the code works around:

- In JDT, a generic type with an error type argument is an `ErrorType` itself (`TypesRegistry.asTypeElement`, `TypesExtensions.isDeclaredOrErasureIsDeclared`).
- javac may only report `<error>` as name of an error type, JDT reports the simple name (`TypesRegistry`, `TypeElementNotFoundException`).
- JDT elements need a "clean resolve" via `TypeElementFromCompilerCache` (Eclipse bugs 498022, 547970); Eclipse may return type elements for nonexistent types (filtered by kind).
- Eclipse incremental builds can omit parameter names, run multiple "last rounds", and forget reported errors of dependent classes (bug 419769, `MessageCollector`).
- ECJ's batch Filer refuses to create a source file for any type the compiler already knows, also for a class file on the class path, for example one written to the output directory by a concurrent IDE build (eclipse-jdt/eclipse.jdt.core#1482, formerly bug 540090). javac only warns in that case. `JapkitProcessor.writeSourceFile` reports this as an error on the annotated class instead of an internal compiler error.

javac 21 does not provide type-use annotations of elements read from class files (JDK-8225377), unless `-XDaddTypeAnnotationsToSymbol=true` is set (backport in 21.0.8, disabled by default by JDK-8360406). Since JDK 22, this is the default; ECJ is not affected. This concerns templates from jars or from another compilation (for example, templates in `src/main` used by examples in `src/test`), not templates compiled together with the annotated classes. Without the option, the annotations are silently missing in the generated code. `japkit-test` sets the option and runs the processor also for its test sources (`TypeUseClassFileTest`) to cover this case.

Type-use annotations on compiler types are provided by both compilers, but the details (for example, for declaration annotations that are also type annotations) are compiler-specific. Changes affecting type-use annotations must therefore be tested with both compilers (see below). For the type-use feature test, javac and ECJ generate identical source.

Relevant implementation points:

- `japkit-annotation-processor/src/main/java/de/japkit/processor/JapkitProcessor.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/rules/RuleFactory.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/rules/RuleUtils.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/rules/MemberRuleSupport.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/rules/AnnotationMappingRule.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/rules/TypeResolver.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/services/TypesExtensions.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/services/TypesRegistry.xtend`
- `japkit-annotation-processor/src/main/java/de/japkit/model/GenParameterizable.java`
- `japkit-annotation-processor/src/main/java/de/japkit/processor/JavaEmitter.xtend`
- `japkit-annotationtemplates/src/main/java/de/japkit/annotationtemplates/AnnotationTemplatesTemplate.java`
## Extension and test workflow

Before adding a capability, trace it through the meta-annotation API, rule construction, generated model, and emitter. Reuse shared rule/type helpers where possible; avoid implementing behavior only in one rule if it applies to fields, method return types, parameters, or other generated elements.

Feature tests in `japkit-test` are executable examples and user documentation. Add or extend a focused feature package with a template, trigger, example, package description, and test that checks generated behavior. For processor changes, validate with the smallest relevant test first, then ensure the full reactor and both supported compiler paths (javac and ecj) remain valid when the change affects generated source.

Before implementing, derive the test cases from the flows above: for each way a type or annotation reaches the generated model (template element, type function, source element, annotation value, generated class, copied member) and for each declaration position (field, return, parameter, accessor, superclass, interface), decide the expected behavior and cover it. Compare the generated sources (`japkit-test/target/src/main/generated-sources`) of both compilers.

`japkit-test` can run the processor within ECJ via the `jdt` profile (mirrors the `jdt` profile of `japkit-examples`):

```shell
mvn -B install -DskipTests                 # processor jars are needed, see copilot-instructions
mvn -B test -pl japkit-test -P jdt         # ECJ; -Decj.version=... to override
```

ECJ reports many lint warnings (unused imports) for japkit-test; they are not errors. `japkit-test` depends on `japkit-annotationtemplates` (optional) to test the generated annotation templates (`Valid_`, ...).
