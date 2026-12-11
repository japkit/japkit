package de.japkit.annotationtemplates;

import static de.japkit.metaannotations.classselectors.ClassSelectorKind.INNER_CLASS_NAME;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

import javax.lang.model.element.ElementKind;

import de.japkit.annotations.AnnotationTemplate;
import de.japkit.annotations.RuntimeMetadata;
import de.japkit.annotationtemplates.AnnotationTemplatesTemplate.AnnotationName_.AnnotationTemplateAVMembers;
import de.japkit.functions.SrcSingleValueType;
import de.japkit.metaannotations.AV;
import de.japkit.metaannotations.Annotation;
import de.japkit.metaannotations.Clazz;
import de.japkit.metaannotations.Matcher;
import de.japkit.metaannotations.Method;
import de.japkit.metaannotations.Template;
import de.japkit.metaannotations.TemplateCall;
import de.japkit.metaannotations.Var;
import de.japkit.metaannotations.classselectors.ClassSelector;

@RuntimeMetadata
@Clazz()
public class AnnotationTemplatesTemplate {
	/**
	 * This annotation template will generate an annotation of type {@code #{src.qualifiedName}}. 
	 *
	 */
	@de.japkit.metaannotations.InnerClass(src = "#{triggerAnnotation.targetAnnotations}",
			vars=@Var(name="targetAnnotation", expr="#{src}"),
			nameExpr = "#{src.asElement().simpleName}_",
			kind = ElementKind.ANNOTATION_TYPE,
			templates = @TemplateCall(AnnotationTemplateAVMembers.class),
			annotations = {
					@Annotation(targetAnnotation = AnnotationTemplate.class, values = @AV(name = "targetAnnotation", expr = "#{src}")),
					// If the target annotation can be used on types, the annotation template can be used there, too.
					// Without @Target, an annotation is applicable in all declaration contexts. So, those are kept.
					@Annotation(targetAnnotation = Target.class,
							cond = "#{src.asElement().at['java.lang.annotation.Target'] != null && src.asElement().at['java.lang.annotation.Target'].value.stream().map(t -> t.simpleName.toString()).toList().contains('TYPE_USE')}",
							values = @AV(name = "value",
									expr = "#{['ANNOTATION_TYPE', 'CONSTRUCTOR', 'FIELD', 'LOCAL_VARIABLE', 'METHOD', 'MODULE', 'PACKAGE', 'PARAMETER', 'RECORD_COMPONENT', 'TYPE', 'TYPE_PARAMETER', 'TYPE_USE']}")) })
	//Does not work, since japkit annotations are not copied:
	//@de.japkit.annotations.AnnotationTemplate(targetAnnotation = SrcType.class)
	public @interface AnnotationName_ {
		
		/**
		 * An expression to determine the source object for generating this annotation(s).
		 * The source element is available as "src" in expressions and is used in
		 * matchers and other rules. If the src expression is not set, the src
		 * element of the element hosting the annotation is used.
		 * @return
		 */
		String _src() default "";

		/**
		 * 
		 * @return the language of the src expression. Defaults to Java EL.
		 */
		String _srcLang() default "";
				
		/**
		 * As an alternative to the src expression, a function can be called to determine the source object.
		 * 
		 * @return
		 */
		Class<?>[] _srcFun() default {};

		/**
		 * @return expression to determine if the annotation shall be generated. Default is true.
		 */
		String _cond() default "";
		
		/** 
		 * @return the expression language for the condition expression.
		 */
		String _condLang() default "";
		
		/** 
		 * @return as an alternative to the cond expression, a boolean function can be called.
		 */
		Class<?>[] _condFun() default {};

		/**
		 * Only applies if this annotation template is used on a type in the template, for example on a type argument
		 * (type-use annotation). The kinds of declarations in whose types the annotation is generated: FIELD (field
		 * type), METHOD (return type), PARAMETER (parameter type), TYPE (superclass and interfaces). By default, it is
		 * generated in the types of all declarations. For example, {@code List<@Valid_(_inTypesOf = ElementType.FIELD) SrcType>}
		 * generates {@code @Valid} in the type of a field, but not in the types of its getter and setter.
		 * 
		 * @return the kinds of declarations
		 */
		@Method(cond = "#{src.asElement().at['java.lang.annotation.Target'] != null && src.asElement().at['java.lang.annotation.Target'].value.stream().map(t -> t.simpleName.toString()).toList().contains('TYPE_USE')}")
		ElementType[] _inTypesOf() default {};
		
		@Template(src = "#{elements.declaredMethods(src.asElement())}")
		public @interface AnnotationTemplateAVMembers {
			/**
			 * @return a constant value for annotation value '#{name}'.
			 * @see #{targetAnnotation.qualifiedName}##{name}()
			 */
			@Method
			SrcSingleValueType[]  $name$() default {};
			
			@Matcher(condition="#{src.singleValueType.kind == 'DECLARED' && src.singleValueType.asElement.kind == 'ANNOTATION_TYPE'}")
			class isAnnotationType{};
			
			/**
			 * @return the annotation template to generate the value of annotation value '#{name}'. 
			 * 	Can be used as alternative to {@code #{name}()} if the value is not constant.
			 */
			@Method(condFun = isAnnotationType.class)
			AnnotationTemplateType[] $name$_() default {}; 
			
			@ClassSelector(kind=INNER_CLASS_NAME, expr="#{src.singleValueType.asElement.simpleName}_", enclosing=GenClassEnclosingClass.class)
			@interface AnnotationTemplateType{}
			
			@ClassSelector(expr="#{genClass.enclosingElement.asType()}")
			@interface GenClassEnclosingClass{}

			/**
			 * @return expression to determine if the annotation value '#{name}' shall be generated. Default is true.
			 */
			String $name$_cond() default "";
			
			/** 
			 * @return the expression language for the condition expression for '#{name}'.
			 */
			String $name$_condLang() default "";
			
			/** 
			 * @return as an alternative to the cond expression, a boolean function can be called to determine if the annotation value '#{name}' shall be generated.
			 */
			Class<?>[] $name$_condFun() default {};

			/**
			 * 
			 * @return the src expression for generating annotation value '#{name}'. If this results in a collection, an array will be generated.
			 */
			///??? Was macht das bei einfachen annotation values???
			String $name$_src() default "";

			/**
			 * 
			 * @return the expression for the value of annotation value '#{name}'. 
			 * Can be used as alternative to {@code #{name}()} if the value is not constant.
			 */
			String $name$_expr() default "";

		}

	}
}
