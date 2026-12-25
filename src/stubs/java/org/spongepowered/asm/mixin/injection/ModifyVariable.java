package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;@Retention(RetentionPolicy.RUNTIME)public @interface ModifyVariable{String[] method();At at();int ordinal() default -1;boolean argsOnly() default false;boolean remap() default true;int require() default -1;}
